package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.BusinessRecord
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.preferences.UserPrefsStore
import com.example.data.repository.NexoraBusinessOpsRepository
import com.example.data.repository.NexoraMarketplaceRepository
import com.example.data.repository.NexoraUserRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalNexoraStrings
import com.example.i18n.stringsFor
import com.example.ui.auth.WelcomeAuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.components.NexoraTopBar
import com.example.ui.components.RoleSwitcherBottomSheet
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.BusinessDashboardScreen
import com.example.ui.screens.BusinessRegistrationScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.CrmAndOpsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NexoraAiScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PaymentResultScreen
import com.example.ui.screens.ProfileAndRolesScreen
import com.example.ui.screens.ReportsAndInvoicesScreen
import com.example.ui.screens.SettingsPrivacyScreen
import com.example.ui.screens.SupportCentreScreen
import com.example.ui.theme.NexoraOneTheme
import com.example.viewmodel.NexoraAiViewModel
import com.example.viewmodel.NexoraMainViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class TopLevelTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private fun <T> UiState<T>.dataOr(fallback: T): T =
    if (this is UiState.Success) this.data else fallback

@Composable
fun NexoraAppRoot() {
    val context = LocalContext.current
    val prefsStore = remember(context) { UserPrefsStore(context.applicationContext) }
    val language by prefsStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
    val darkMode by prefsStore.darkModeFlow.collectAsStateWithLifecycle(initialValue = false)
    val offlineMode by prefsStore.offlineModeFlow.collectAsStateWithLifecycle(initialValue = false)
    val scope = rememberCoroutineScope()

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    NexoraOneTheme(darkTheme = darkMode) {
        CompositionLocalProvider(
            LocalLayoutDirection provides language.layoutDirection,
            LocalNexoraStrings provides stringsFor(language),
            LocalAppLanguage provides language
        ) {
            val user = currentUser
            if (user == null) {
                WelcomeAuthScreen(
                    onSelectLanguage = { selected -> scope.launch { prefsStore.setLanguage(selected) } },
                    onAuthSuccess = {}
                )
            } else {
                key(user.uid) {
                    AuthenticatedNexoraShell(
                        currentUserId = user.uid,
                        prefsStore = prefsStore,
                        darkMode = darkMode,
                        offlineMode = offlineMode
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedNexoraShell(
    currentUserId: String,
    prefsStore: UserPrefsStore,
    darkMode: Boolean,
    offlineMode: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalNexoraStrings.current
    val lang = LocalAppLanguage.current

    val mainViewModel: NexoraMainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                NexoraMainViewModel(
                    db = db,
                    userRepo = NexoraUserRepository(db),
                    marketRepo = NexoraMarketplaceRepository(db),
                    opsRepo = NexoraBusinessOpsRepository(db),
                    prefsStore = prefsStore,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val aiViewModel: NexoraAiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { NexoraAiViewModel() }
        }
    )

    val profileState by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val addressesState by mainViewModel.addresses.collectAsStateWithLifecycle()
    val cartState by mainViewModel.cartItems.collectAsStateWithLifecycle()
    val favoritesState by mainViewModel.favorites.collectAsStateWithLifecycle()
    val notificationsState by mainViewModel.notifications.collectAsStateWithLifecycle()
    val offlineDraftsState by mainViewModel.offlineDrafts.collectAsStateWithLifecycle()
    val listingsState by mainViewModel.listings.collectAsStateWithLifecycle()
    val myListingsState by mainViewModel.myListings.collectAsStateWithLifecycle()
    val myBusinessesState by mainViewModel.myBusinesses.collectAsStateWithLifecycle()
    val buyerOrdersState by mainViewModel.buyerOrders.collectAsStateWithLifecycle()
    val sellerOrdersState by mainViewModel.sellerOrders.collectAsStateWithLifecycle()
    val deliveryOrdersState by mainViewModel.deliveryOrders.collectAsStateWithLifecycle()
    val customerBookingsState by mainViewModel.customerBookings.collectAsStateWithLifecycle()
    val providerBookingsState by mainViewModel.providerBookings.collectAsStateWithLifecycle()
    val conversationsState by mainViewModel.conversations.collectAsStateWithLifecycle()
    val ticketsState by mainViewModel.myTickets.collectAsStateWithLifecycle()
    val bizRecordsState by mainViewModel.selectedBusinessRecords.collectAsStateWithLifecycle()
    val reviewsState by mainViewModel.selectedListingReviews.collectAsStateWithLifecycle()
    val messagesState by mainViewModel.selectedMessages.collectAsStateWithLifecycle()

    val isAdmin by mainViewModel.isAdminUser.collectAsStateWithLifecycle()
    val selectedBusinessId by mainViewModel.selectedBusinessId.collectAsStateWithLifecycle()
    val lastCheckoutOrder by mainViewModel.lastCheckoutOrder.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()
    val isBusy by mainViewModel.isBusy.collectAsStateWithLifecycle()

    val adminBusinessesState by mainViewModel.adminBusinesses.collectAsStateWithLifecycle()
    val adminTicketsState by mainViewModel.adminTickets.collectAsStateWithLifecycle()
    val adminListingsState by mainViewModel.adminListings.collectAsStateWithLifecycle()
    val adminUsersState by mainViewModel.adminUsers.collectAsStateWithLifecycle()
    val auditLogsState by mainViewModel.auditLogs.collectAsStateWithLifecycle()

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    val profile: UserProfile? = profileState.dataOr(null)
    val activeRole = remember(profile) { UserRole.fromKey(profile?.activeRole) }
    val userRoles = remember(profile) {
        (profile?.roles ?: listOf(UserRole.CUSTOMER.key)).map { UserRole.fromKey(it) }
    }
    val cart = cartState.dataOr(emptyList())
    val notifications = notificationsState.dataOr(emptyList())
    val listings = listingsState.dataOr(emptyList())
    val myBusinesses = myBusinessesState.dataOr(emptyList())
    val buyerOrders = buyerOrdersState.dataOr(emptyList())
    val sellerOrders = sellerOrdersState.dataOr(emptyList())
    val deliveryOrders = deliveryOrdersState.dataOr(emptyList())
    val bizRecords = bizRecordsState.dataOr(emptyList())

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearBanner()
        }
    }

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: "home"
    var showRoleSheet by remember { mutableStateOf(false) }

    val topLevelTabs = listOf(
        TopLevelTab("home", strings.navHome, Icons.Filled.Home, "bottom_nav_home"),
        TopLevelTab("marketplace", strings.navMarket, Icons.Filled.Storefront, "bottom_nav_market"),
        TopLevelTab("orders", strings.navOrders, Icons.Filled.ReceiptLong, "bottom_nav_orders"),
        TopLevelTab("business_dashboard", strings.navBusiness, Icons.Filled.BusinessCenter, "bottom_nav_business"),
        TopLevelTab("nexora_ai", strings.navAi, Icons.Filled.AutoAwesome, "bottom_nav_ai")
    )
    val isTopLevel = topLevelTabs.any { it.route == currentRoute }

    val screenTitle = when {
        currentRoute == "home" -> strings.appName
        currentRoute == "marketplace" -> strings.navMarket
        currentRoute.startsWith("listing_detail") -> "Details"
        currentRoute == "cart" -> "Cart (${cart.sumOf { it.quantity }})"
        currentRoute == "checkout" -> strings.checkout
        currentRoute == "payment_result" -> "Payment"
        currentRoute == "orders" -> strings.orderHistory
        currentRoute == "bookings" -> strings.bookingsAndQuotes
        currentRoute == "messages" -> strings.navMessages
        currentRoute.startsWith("chat_thread") -> strings.navMessages
        currentRoute == "nexora_ai" -> strings.nexoraAiTitle
        currentRoute == "notifications" -> strings.notifications
        currentRoute == "profile" -> strings.navProfile
        currentRoute == "business_register" -> strings.registerBusiness
        currentRoute == "business_dashboard" -> strings.navBusiness
        currentRoute == "inventory" -> strings.inventory
        currentRoute == "crm_ops" -> strings.crmAndOps
        currentRoute == "reports_invoices" -> strings.financialReports
        currentRoute == "settings" -> strings.settings
        currentRoute == "support" -> strings.supportCentre
        currentRoute == "admin" -> strings.adminPanel
        else -> strings.appName
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                NexoraTopBar(
                    title = screenTitle,
                    activeRole = activeRole,
                    cartCount = cart.sumOf { it.quantity }.toInt(),
                    unreadNotifications = notifications.count { it.unread },
                    canGoBack = !isTopLevel,
                    onBack = { navController.popBackStack() },
                    onOpenRoleSwitcher = { showRoleSheet = true },
                    onOpenCart = { navController.navigate("cart") },
                    onOpenNotifications = { navController.navigate("notifications") },
                    onCycleLanguage = {
                        val next = when (lang) {
                            AppLanguage.EN -> AppLanguage.HI
                            AppLanguage.HI -> AppLanguage.UR
                            AppLanguage.UR -> AppLanguage.EN
                        }
                        mainViewModel.setLanguage(next)
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        topLevelTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        topLevelTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeDashboardScreen(
                                profile = profile,
                                activeRole = activeRole,
                                isAdmin = isAdmin,
                                listings = listings,
                                myBusinesses = myBusinesses,
                                buyerOrders = buyerOrders,
                                sellerOrders = sellerOrders,
                                bookings = customerBookingsState.dataOr(emptyList()),
                                onNavigate = { navController.navigate(it) },
                                onOpenListing = { lid -> navController.navigate("listing_detail/$lid") },
                                onOpenRoleSwitcher = { showRoleSheet = true }
                            )
                        }
                        composable("marketplace") {
                            MarketplaceScreen(
                                listings = listings,
                                favorites = favoritesState.dataOr(emptyList()),
                                onOpenListing = { lid -> navController.navigate("listing_detail/$lid") },
                                onAddToCart = { mainViewModel.addToCart(it) },
                                onToggleFavorite = { item, isFav -> mainViewModel.toggleFavorite(item, isFav) }
                            )
                        }
                        composable(
                            route = "listing_detail/{listingId}",
                            arguments = listOf(navArgument("listingId") { type = NavType.StringType })
                        ) { entry ->
                            val lid = entry.arguments?.getString("listingId") ?: ""
                            val listing = listings.firstOrNull { it.id == lid }
                            val isFav = favoritesState.dataOr(emptyList()).any { it.listingId == lid }
                            ListingDetailScreen(
                                listing = listing,
                                reviews = reviewsState.dataOr(emptyList()),
                                isFavorite = isFav,
                                buyerName = profile?.displayName ?: "Customer",
                                onLoadReviews = { mainViewModel.selectListingForReviews(it) },
                                onAddToCart = { mainViewModel.addToCart(it) },
                                onToggleFavorite = { item, fav -> mainViewModel.toggleFavorite(item, fav) },
                                onBookOrQuote = { item, type, slot, city, notes ->
                                    mainViewModel.createBooking(item, type, slot, city, notes)
                                },
                                onChatSeller = { item ->
                                    mainViewModel.startConversation(item.ownerId, "${item.businessName} • ${item.title}") { convId ->
                                        navController.navigate("chat_thread/$convId")
                                    }
                                },
                                onSubmitReview = { item, author, rating, comment ->
                                    mainViewModel.addReview(item, author, rating, comment)
                                },
                                onReportListing = { item, reason ->
                                    mainViewModel.submitTicket("FRAUD_REPORT", "Listing report: ${item.title}", reason, item.id)
                                }
                            )
                        }
                        composable("cart") {
                            CartScreen(
                                cartItems = cart,
                                addresses = addressesState.dataOr(emptyList()),
                                onUpdateQuantity = { id, qty -> mainViewModel.updateCartQuantity(id, qty) },
                                onAddAddress = { l, r, p, st, c, pin -> mainViewModel.addAddress(l, r, p, st, c, pin) },
                                onDeleteAddress = { mainViewModel.deleteAddress(it) },
                                onProceedToCheckout = { navController.navigate("checkout") }
                            )
                        }
                        composable("checkout") {
                            CheckoutScreen(
                                profile = profile,
                                cartItems = cart,
                                addresses = addressesState.dataOr(emptyList()),
                                isBusy = isBusy,
                                onPlaceSandboxOrder = { name, city, addr, method, simFail ->
                                    mainViewModel.placeSandboxOrder(cart, name, city, addr, method, simFail) {
                                        navController.navigate("payment_result") {
                                            popUpTo("cart") { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }
                        composable("payment_result") {
                            PaymentResultScreen(
                                order = lastCheckoutOrder,
                                onViewOrders = {
                                    navController.navigate("orders") { popUpTo("home") }
                                },
                                onBackHome = {
                                    navController.navigate("home") { popUpTo("home") { inclusive = true } }
                                }
                            )
                        }
                        composable("orders") {
                            OrdersScreen(
                                activeRole = activeRole,
                                buyerOrders = buyerOrders,
                                sellerOrders = sellerOrders,
                                deliveryOrders = deliveryOrders,
                                onUpdateOrderStatus = { id, st -> mainViewModel.updateOrderStatus(id, st) },
                                onRequestRefund = { mainViewModel.requestRefund(it) },
                                onApproveRefund = { mainViewModel.approveSandboxRefund(it) }
                            )
                        }
                        composable("bookings") {
                            BookingsScreen(
                                customerBookings = customerBookingsState.dataOr(emptyList()),
                                providerBookings = providerBookingsState.dataOr(emptyList()),
                                onUpdateBooking = { id, st, amt -> mainViewModel.updateBookingStatus(id, st, amt) }
                            )
                        }
                        composable("messages") {
                            MessagesScreen(
                                conversations = conversationsState.dataOr(emptyList()),
                                onOpenConversation = { cid ->
                                    mainViewModel.selectConversation(cid)
                                    navController.navigate("chat_thread/$cid")
                                }
                            )
                        }
                        composable(
                            route = "chat_thread/{convId}",
                            arguments = listOf(navArgument("convId") { type = NavType.StringType })
                        ) { entry ->
                            val cid = entry.arguments?.getString("convId") ?: ""
                            val conv = conversationsState.dataOr(emptyList()).firstOrNull { it.id == cid }
                            ChatThreadScreen(
                                conversation = conv,
                                messages = messagesState.dataOr(emptyList()),
                                currentUserId = currentUserId,
                                onLoadThread = { mainViewModel.selectConversation(it) },
                                onSendMessage = { c, txt -> mainViewModel.sendMessage(c, txt) }
                            )
                        }
                        composable("nexora_ai") {
                            val activeBiz = myBusinesses.firstOrNull { it.id == selectedBusinessId } ?: myBusinesses.firstOrNull()
                            val totalRev = sellerOrders.filter { it.paymentStatus == "SANDBOX_VERIFIED" }.sumOf { it.totalAmount }
                            val totalExp = bizRecords.filter { it.recordType == "EXPENSE" }.sumOf { it.amount }
                            val contextSummary = buildString {
                                append("Role=${activeRole.key}; City=${profile?.city ?: "Srinagar"}; ")
                                append("MarketplaceCount=${listings.size}; BuyerOrders=${buyerOrders.size}; ")
                                if (activeRole.isBusinessSuiteRole && activeBiz != null) {
                                    append("Business=${activeBiz.name} (${activeBiz.verificationStatus}); ")
                                    append("SellerOrders=${sellerOrders.size}; SandboxRevenue=₹${totalRev.toLong()}; Expenses=₹${totalExp.toLong()}; ")
                                    append("CatalogTop=${listings.take(4).joinToString { it.title }}")
                                } else {
                                    append("FeaturedCatalog=${listings.take(5).joinToString { "${it.title} (₹${it.price.toLong()}, ${it.city})" }}")
                                }
                            }
                            NexoraAiScreen(
                                messages = aiMessages,
                                uiState = aiUiState,
                                roleContextSummary = contextSummary,
                                isBusinessRole = activeRole.isBusinessSuiteRole,
                                onAskAi = { p, ctx, l -> aiViewModel.askNexoraAi(p, ctx, l) },
                                onNavigateToOrders = { navController.navigate("orders") }
                            )
                        }
                        composable("notifications") {
                            NotificationsScreen(
                                notifications = notifications,
                                onMarkRead = { mainViewModel.markNotificationRead(it) }
                            )
                        }
                        composable("profile") {
                            ProfileAndRolesScreen(
                                profile = profile,
                                favorites = favoritesState.dataOr(emptyList()),
                                onSaveProfile = { name, phone, city, roles, act ->
                                    mainViewModel.saveUserProfile(
                                        displayName = name,
                                        phone = phone,
                                        city = city,
                                        roles = roles,
                                        activeRole = act,
                                        language = lang.code,
                                        onboardingCompleted = true,
                                        consentAccepted = profile?.consentAccepted ?: true,
                                        offlineDraftsEnabled = offlineMode
                                    )
                                },
                                onOpenListing = { lid -> navController.navigate("listing_detail/$lid") }
                            )
                        }
                        composable("business_register") {
                            BusinessRegistrationScreen(
                                isBusy = isBusy,
                                onRegister = { name, type, cat, city, desc ->
                                    mainViewModel.registerBusiness(name, type, cat, city, desc)
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable("business_dashboard") {
                            BusinessDashboardScreen(
                                myBusinesses = myBusinesses,
                                selectedBusinessId = selectedBusinessId,
                                myListings = myListingsState.dataOr(emptyList()),
                                sellerOrders = sellerOrders,
                                businessRecords = bizRecords,
                                onSelectBusiness = { mainViewModel.selectBusiness(it) },
                                onNavigate = { navController.navigate(it) }
                            )
                        }
                        composable("inventory") {
                            val activeBiz = myBusinesses.firstOrNull { it.id == selectedBusinessId } ?: myBusinesses.firstOrNull()
                            InventoryScreen(
                                activeBusiness = activeBiz,
                                myListings = myListingsState.dataOr(emptyList()),
                                onCreateListing = { biz, t, d, c, lt, p, op, st, city, u ->
                                    mainViewModel.createListing(biz, t, d, c, lt, p, op, st, city, u)
                                },
                                onUpdateStockPrice = { id, p, st -> mainViewModel.updateListingStockPrice(id, p, st) }
                            )
                        }
                        composable("crm_ops") {
                            val activeBiz = myBusinesses.firstOrNull { it.id == selectedBusinessId } ?: myBusinesses.firstOrNull()
                            CrmAndOpsScreen(
                                activeBusiness = activeBiz,
                                records = bizRecords,
                                onAddRecord = { bid, rt, t, s, amt, st ->
                                    mainViewModel.addBusinessRecord(bid, rt, t, s, amt, st)
                                },
                                onUpdateStatus = { bid, rid, st -> mainViewModel.updateBusinessRecordStatus(bid, rid, st) }
                            )
                        }
                        composable("reports_invoices") {
                            val activeBiz = myBusinesses.firstOrNull { it.id == selectedBusinessId } ?: myBusinesses.firstOrNull()
                            ReportsAndInvoicesScreen(
                                activeBusiness = activeBiz,
                                records = bizRecords,
                                sellerOrders = sellerOrders,
                                onAddFinancialRecord = { bid, rt, t, s, amt, st ->
                                    mainViewModel.addBusinessRecord(bid, rt, t, s, amt, st)
                                }
                            )
                        }
                        composable("settings") {
                            SettingsPrivacyScreen(
                                profile = profile,
                                darkMode = darkMode,
                                offlineMode = offlineMode,
                                offlineDrafts = offlineDraftsState.dataOr(emptyList()),
                                onSelectLanguage = { mainViewModel.setLanguage(it) },
                                onToggleDarkMode = { mainViewModel.setDarkMode(it) },
                                onToggleOfflineMode = { mainViewModel.setOfflineMode(it) },
                                onUpdateConsent = { accepted ->
                                    mainViewModel.saveUserProfile(
                                        displayName = profile?.displayName ?: "Nexora User",
                                        phone = profile?.phone ?: "",
                                        city = profile?.city ?: "Srinagar",
                                        roles = profile?.roles ?: listOf(UserRole.CUSTOMER.key),
                                        activeRole = profile?.activeRole ?: UserRole.CUSTOMER.key,
                                        language = lang.code,
                                        onboardingCompleted = true,
                                        consentAccepted = accepted,
                                        offlineDraftsEnabled = offlineMode
                                    )
                                },
                                onSaveOfflineDraft = { dt, t, s -> mainViewModel.saveOfflineDraft(dt, t, s) },
                                onSignOut = { signOutUser(context, scope) }
                            )
                        }
                        composable("support") {
                            SupportCentreScreen(
                                tickets = ticketsState.dataOr(emptyList()),
                                onSubmitTicket = { type, subj, desc -> mainViewModel.submitTicket(type, subj, desc) }
                            )
                        }
                        composable("admin") {
                            AdminPanelScreen(
                                isAdmin = isAdmin,
                                businesses = adminBusinessesState.dataOr(emptyList()),
                                listings = adminListingsState.dataOr(emptyList()),
                                tickets = adminTicketsState.dataOr(emptyList()),
                                users = adminUsersState.dataOr(emptyList()),
                                auditLogs = auditLogsState.dataOr(emptyList()),
                                onVerifyBusiness = { bid, st -> mainViewModel.adminVerifyBusiness(bid, st) },
                                onModerateListing = { lid, st -> mainViewModel.adminModerateListing(lid, st) },
                                onResolveTicket = { tid, st, note -> mainViewModel.adminResolveTicket(tid, st, note) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRoleSheet) {
        RoleSwitcherBottomSheet(
            activeRole = activeRole,
            userRoles = userRoles,
            isAdmin = isAdmin,
            onDismiss = { showRoleSheet = false },
            onSelectRole = { selected ->
                mainViewModel.switchRole(selected)
                if (selected == UserRole.ADMIN && isAdmin) {
                    navController.navigate("admin")
                } else if (selected.isBusinessSuiteRole) {
                    navController.navigate("business_dashboard")
                } else if (selected == UserRole.DELIVERY_PARTNER) {
                    navController.navigate("orders")
                }
            }
        )
    }
}
