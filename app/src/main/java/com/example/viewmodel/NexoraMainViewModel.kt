package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppNotification
import com.example.data.model.AuditLog
import com.example.data.model.BookingRecord
import com.example.data.model.BusinessRecord
import com.example.data.model.BusinessWorkspace
import com.example.data.model.CartItem
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.DeliveryAddress
import com.example.data.model.FavoriteItem
import com.example.data.model.MarketplaceListing
import com.example.data.model.OfflineDraft
import com.example.data.model.OrderRecord
import com.example.data.model.ReviewRecord
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.preferences.UserPrefsStore
import com.example.data.repository.NexoraBusinessOpsRepository
import com.example.data.repository.NexoraMarketplaceRepository
import com.example.data.repository.NexoraUserRepository
import com.example.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class NexoraMainViewModel(
    private val db: FirebaseFirestore,
    private val userRepo: NexoraUserRepository,
    private val marketRepo: NexoraMarketplaceRepository,
    private val opsRepo: NexoraBusinessOpsRepository,
    private val prefsStore: UserPrefsStore,
    val currentUserId: String
) : ViewModel() {

    private val _isAdminUser = MutableStateFlow(false)
    val isAdminUser: StateFlow<Boolean> = _isAdminUser.asStateFlow()

    private val _selectedBusinessId = MutableStateFlow<String?>(null)
    val selectedBusinessId: StateFlow<String?> = _selectedBusinessId.asStateFlow()

    private val _selectedListingId = MutableStateFlow<String?>(null)
    private val _selectedConversationId = MutableStateFlow<String?>(null)

    private val _lastCheckoutOrder = MutableStateFlow<OrderRecord?>(null)
    val lastCheckoutOrder: StateFlow<OrderRecord?> = _lastCheckoutOrder.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("NexoraVM", "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        userRepo.observeProfile(currentUserId).toUiStateFlow("profile")

    val addresses: StateFlow<UiState<List<DeliveryAddress>>> =
        userRepo.observeAddresses(currentUserId).toUiStateFlow("addresses")

    val cartItems: StateFlow<UiState<List<CartItem>>> =
        userRepo.observeCart(currentUserId).toUiStateFlow("cart")

    val favorites: StateFlow<UiState<List<FavoriteItem>>> =
        userRepo.observeFavorites(currentUserId).toUiStateFlow("favorites")

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        userRepo.observeNotifications(currentUserId).toUiStateFlow("notifications")

    val offlineDrafts: StateFlow<UiState<List<OfflineDraft>>> =
        userRepo.observeOfflineDrafts(currentUserId).toUiStateFlow("offline_drafts")

    val listings: StateFlow<UiState<List<MarketplaceListing>>> =
        marketRepo.observeApprovedListings(currentUserId).toUiStateFlow("listings")

    val myListings: StateFlow<UiState<List<MarketplaceListing>>> =
        marketRepo.observeMyListings(currentUserId).toUiStateFlow("my_listings")

    val publicBusinesses: StateFlow<UiState<List<BusinessWorkspace>>> =
        marketRepo.observePublicBusinesses(currentUserId).toUiStateFlow("public_businesses")

    val myBusinesses: StateFlow<UiState<List<BusinessWorkspace>>> =
        marketRepo.observeMyBusinesses(currentUserId).toUiStateFlow("my_businesses")

    val buyerOrders: StateFlow<UiState<List<OrderRecord>>> =
        opsRepo.observeBuyerOrders(currentUserId).toUiStateFlow("buyer_orders")

    val sellerOrders: StateFlow<UiState<List<OrderRecord>>> =
        opsRepo.observeSellerOrders(currentUserId).toUiStateFlow("seller_orders")

    val deliveryOrders: StateFlow<UiState<List<OrderRecord>>> =
        opsRepo.observeDeliveryOrders(currentUserId).toUiStateFlow("delivery_orders")

    val customerBookings: StateFlow<UiState<List<BookingRecord>>> =
        opsRepo.observeCustomerBookings(currentUserId).toUiStateFlow("customer_bookings")

    val providerBookings: StateFlow<UiState<List<BookingRecord>>> =
        opsRepo.observeProviderBookings(currentUserId).toUiStateFlow("provider_bookings")

    val conversations: StateFlow<UiState<List<Conversation>>> =
        opsRepo.observeConversations(currentUserId).toUiStateFlow("conversations")

    val myTickets: StateFlow<UiState<List<SupportTicket>>> =
        opsRepo.observeMyTickets(currentUserId).toUiStateFlow("support_tickets")

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedBusinessRecords: StateFlow<UiState<List<BusinessRecord>>> =
        _selectedBusinessId.flatMapLatest { bizId ->
            if (bizId.isNullOrBlank()) flowOf(emptyList())
            else opsRepo.observeBusinessRecords(bizId, currentUserId)
        }.toUiStateFlow("business_records")

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedListingReviews: StateFlow<UiState<List<ReviewRecord>>> =
        _selectedListingId.flatMapLatest { lid ->
            if (lid.isNullOrBlank()) flowOf(emptyList())
            else marketRepo.observeReviews(lid, currentUserId)
        }.toUiStateFlow("reviews")

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedMessages: StateFlow<UiState<List<ChatMessage>>> =
        _selectedConversationId.flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else opsRepo.observeMessages(cid, currentUserId)
        }.toUiStateFlow("messages")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminBusinesses: StateFlow<UiState<List<BusinessWorkspace>>> =
        _isAdminUser.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(emptyList())
            else opsRepo.observeAllBusinessesForAdmin(currentUserId)
        }.toUiStateFlow("admin_businesses")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminTickets: StateFlow<UiState<List<SupportTicket>>> =
        _isAdminUser.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(emptyList())
            else opsRepo.observeAllTicketsForAdmin(currentUserId)
        }.toUiStateFlow("admin_tickets")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminListings: StateFlow<UiState<List<MarketplaceListing>>> =
        _isAdminUser.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(emptyList())
            else opsRepo.observeAllListingsForAdmin(currentUserId)
        }.toUiStateFlow("admin_listings")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminUsers: StateFlow<UiState<List<UserProfile>>> =
        _isAdminUser.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(emptyList())
            else opsRepo.observeAllUsersForAdmin(currentUserId)
        }.toUiStateFlow("admin_users")

    @OptIn(ExperimentalCoroutinesApi::class)
    val auditLogs: StateFlow<UiState<List<AuditLog>>> =
        _isAdminUser.flatMapLatest { isAdmin ->
            opsRepo.observeAuditLogs(currentUserId, isAdmin)
        }.toUiStateFlow("audit_logs")

    init {
        viewModelScope.launch {
            userRepo.ensureUserProfile("EN")
            marketRepo.seedDemoCatalogIfEmpty()
            checkAdminStatus()
        }
        viewModelScope.launch {
            myBusinesses.collect { state ->
                if (state is UiState.Success && _selectedBusinessId.value == null) {
                    _selectedBusinessId.value = state.data.firstOrNull()?.id
                }
            }
        }
    }

    private suspend fun checkAdminStatus() {
        val user = Firebase.auth.currentUser
        val emailMatch = user?.email.equals("darw57770@gmail.com", ignoreCase = true) && user?.isEmailVerified == true
        val docExists = try {
            db.collection("admins").document(currentUserId).get().await().exists()
        } catch (_: Exception) {
            false
        }
        _isAdminUser.value = emailMatch || docExists
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun selectBusiness(businessId: String) {
        _selectedBusinessId.value = businessId
    }

    fun selectListingForReviews(listingId: String) {
        _selectedListingId.value = listingId
    }

    fun selectConversation(convId: String) {
        _selectedConversationId.value = convId
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            prefsStore.setLanguage(lang)
            userRepo.updateLanguage(lang.code)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setDarkMode(enabled) }
    }

    fun setOfflineMode(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setOfflineMode(enabled) }
    }

    fun switchRole(role: UserRole) {
        viewModelScope.launch {
            userRepo.switchActiveRole(role).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun saveUserProfile(
        displayName: String,
        phone: String,
        city: String,
        roles: List<String>,
        activeRole: String,
        language: String,
        onboardingCompleted: Boolean,
        consentAccepted: Boolean,
        offlineDraftsEnabled: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            userRepo.updateProfile(
                displayName, phone, city, roles, activeRole, language,
                onboardingCompleted, consentAccepted, offlineDraftsEnabled
            ).onSuccess {
                _statusBanner.value = "Profile updated"
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
            _isBusy.value = false
        }
    }

    fun addAddress(label: String, recipient: String, phone: String, street: String, city: String, pincode: String) {
        viewModelScope.launch {
            userRepo.addAddress(label, recipient, phone, street, city, pincode)
                .onSuccess { _statusBanner.value = "Address saved" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            userRepo.deleteAddress(addressId)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun addToCart(listing: MarketplaceListing, quantity: Long = 1L) {
        viewModelScope.launch {
            userRepo.addToCart(listing, quantity)
                .onSuccess { _statusBanner.value = "Added ${listing.title} to cart" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun updateCartQuantity(itemId: String, qty: Long) {
        viewModelScope.launch {
            userRepo.updateCartQuantity(itemId, qty)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun toggleFavorite(listing: MarketplaceListing, isCurrentlyFav: Boolean) {
        viewModelScope.launch {
            userRepo.toggleFavorite(listing, isCurrentlyFav)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun placeSandboxOrder(
        cart: List<CartItem>,
        buyerName: String,
        city: String,
        addressSummary: String,
        paymentMethod: String,
        simulateFailure: Boolean,
        onCompleted: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val idempotencyKey = "nx_${currentUserId.take(8)}_${UUID.randomUUID().toString().take(12)}"
            opsRepo.placeSandboxOrder(
                cartItems = cart,
                buyerName = buyerName,
                deliveryCity = city,
                deliveryAddressSummary = addressSummary,
                paymentMethod = paymentMethod,
                idempotencyKey = idempotencyKey,
                simulateFailure = simulateFailure
            ).onSuccess { order ->
                _lastCheckoutOrder.value = order
                if (!simulateFailure) {
                    userRepo.clearCart(cart.map { it.id })
                    userRepo.addNotification(
                        title = "Sandbox Order ${order.orderStatus}",
                        body = "${order.itemsSummary} • Ref ${order.transactionRef}",
                        type = "ORDER",
                        referenceId = order.id
                    )
                } else {
                    userRepo.addNotification(
                        title = "Sandbox Payment Failed",
                        body = "Simulated failure for ${order.itemsSummary}. No real charge made.",
                        type = "PAYMENT",
                        referenceId = order.id
                    )
                }
                onCompleted()
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Checkout failed"
            }
            _isBusy.value = false
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            opsRepo.updateOrderStatus(orderId, newStatus)
                .onSuccess { _statusBanner.value = "Order updated to $newStatus" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun requestRefund(orderId: String) {
        viewModelScope.launch {
            opsRepo.requestOrderRefund(orderId)
                .onSuccess { _statusBanner.value = "Refund request submitted for review" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun approveSandboxRefund(orderId: String) {
        viewModelScope.launch {
            opsRepo.approveSandboxRefund(orderId)
                .onSuccess { _statusBanner.value = "Sandbox refund processed" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun createBooking(listing: MarketplaceListing, bookingType: String, slot: String, city: String, notes: String) {
        viewModelScope.launch {
            _isBusy.value = true
            opsRepo.createBooking(listing, bookingType, slot, city, notes)
                .onSuccess {
                    userRepo.addNotification(
                        title = if (bookingType == "QUOTATION") "Quotation Requested" else "Appointment Requested",
                        body = "${listing.title} • $slot",
                        type = "BOOKING"
                    )
                    _statusBanner.value = "$bookingType request submitted"
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun updateBookingStatus(bookingId: String, status: String, quotedAmount: Double? = null) {
        viewModelScope.launch {
            opsRepo.updateBookingStatus(bookingId, status, quotedAmount)
                .onSuccess { _statusBanner.value = "Booking updated: $status" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun registerBusiness(name: String, type: String, category: String, city: String, description: String) {
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.registerBusiness(name, type, category, city, description)
                .onSuccess { bizId ->
                    _selectedBusinessId.value = bizId
                    _statusBanner.value = "Business registered (Pending Verification)"
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun createListing(
        business: BusinessWorkspace,
        title: String,
        description: String,
        category: String,
        listingType: String,
        price: Double,
        originalPrice: Double,
        stock: Long,
        city: String,
        unitLabel: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.createListing(business, title, description, category, listingType, price, originalPrice, stock, city, unitLabel)
                .onSuccess { _statusBanner.value = "Listing published" }
                .onFailure { _statusBanner.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun updateListingStockPrice(listingId: String, price: Double, stock: Long) {
        viewModelScope.launch {
            marketRepo.updateListingStockAndPrice(listingId, price, stock)
                .onSuccess { _statusBanner.value = "Inventory updated" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun addBusinessRecord(businessId: String, recordType: String, title: String, subtitle: String, amount: Double, status: String, notes: String = "") {
        viewModelScope.launch {
            opsRepo.addBusinessRecord(businessId, recordType, title, subtitle, amount, status, notes)
                .onSuccess { _statusBanner.value = "$recordType saved" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun updateBusinessRecordStatus(businessId: String, recordId: String, status: String) {
        viewModelScope.launch {
            opsRepo.updateBusinessRecordStatus(businessId, recordId, status)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun addReview(listing: MarketplaceListing, authorName: String, rating: Long, comment: String) {
        viewModelScope.launch {
            marketRepo.addReview(listing, authorName, rating, comment)
                .onSuccess { _statusBanner.value = "Review posted" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun startConversation(sellerId: String, title: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            opsRepo.startOrGetConversation(sellerId, title)
                .onSuccess { convId ->
                    _selectedConversationId.value = convId
                    onReady(convId)
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun sendMessage(conversation: Conversation, text: String) {
        viewModelScope.launch {
            opsRepo.sendMessage(conversation, text)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun submitTicket(type: String, subject: String, description: String, targetId: String = "") {
        viewModelScope.launch {
            opsRepo.submitSupportTicket(type, subject, description, targetId)
                .onSuccess { _statusBanner.value = "Report / Ticket submitted" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { userRepo.markNotificationRead(id) }
    }

    fun saveOfflineDraft(draftType: String, title: String, summary: String) {
        viewModelScope.launch {
            userRepo.saveOfflineDraft(draftType, title, summary)
                .onSuccess { _statusBanner.value = "Offline draft queued & synced" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun adminVerifyBusiness(businessId: String, status: String) {
        viewModelScope.launch {
            opsRepo.adminVerifyBusiness(businessId, status)
                .onSuccess { _statusBanner.value = "Business marked $status" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun adminModerateListing(listingId: String, status: String) {
        viewModelScope.launch {
            opsRepo.adminModerateListing(listingId, status)
                .onSuccess { _statusBanner.value = "Listing moderated: $status" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun adminResolveTicket(ticketId: String, status: String, note: String) {
        viewModelScope.launch {
            opsRepo.adminResolveTicket(ticketId, status, note)
                .onSuccess { _statusBanner.value = "Ticket $status" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }
}
