package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AuditLog
import com.example.data.model.BookingRecord
import com.example.data.model.BusinessRecord
import com.example.data.model.BusinessWorkspace
import com.example.data.model.CartItem
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MarketplaceListing
import com.example.data.model.OrderRecord
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.serverTs
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NexoraBusinessOpsRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required")

    private fun <T> Flow<T>.wrapFirestoreCatch(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val ex = fsError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- Business Private Operations (CRM, Suppliers, Employees, Expenses, Projects, Invoices) ---
    fun observeBusinessRecords(businessId: String, uid: String): Flow<List<BusinessRecord>> = flow {
        val path = "businesses/$businessId/records"
        emitAll(
            db.collection("businesses").document(businessId).collection("records")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BusinessRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, path)
        )
    }

    suspend fun addBusinessRecord(
        businessId: String,
        recordType: String,
        title: String,
        subtitle: String,
        amount: Double,
        status: String,
        notes: String = ""
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("businesses").document(businessId).collection("records").document()
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "businessId" to businessId,
                    "recordType" to recordType,
                    "title" to title.trim().take(120),
                    "subtitle" to subtitle.trim().take(200),
                    "amount" to amount.coerceAtLeast(0.0),
                    "status" to status.take(40),
                    "notes" to notes.trim().take(500),
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "businesses/$businessId/records")
            Result.failure(e)
        }
    }

    suspend fun updateBusinessRecordStatus(businessId: String, recordId: String, status: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("businesses").document(businessId).collection("records").document(recordId)
                .update(mapOf("status" to status.take(40), "updatedAt" to serverTs())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/records/$recordId")
            Result.failure(e)
        }
    }

    // --- Orders & Sandbox Payment Layer ---
    fun observeBuyerOrders(uid: String): Flow<List<OrderRecord>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("buyerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "orders")
        )
    }

    fun observeSellerOrders(uid: String): Flow<List<OrderRecord>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("sellerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "orders")
        )
    }

    fun observeDeliveryOrders(uid: String): Flow<List<OrderRecord>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("deliveryPartnerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "orders")
        )
    }

    suspend fun placeSandboxOrder(
        cartItems: List<CartItem>,
        buyerName: String,
        deliveryCity: String,
        deliveryAddressSummary: String,
        paymentMethod: String,
        idempotencyKey: String,
        simulateFailure: Boolean
    ): Result<OrderRecord> {
        return try {
            val uid = requireUserId()
            require(cartItems.isNotEmpty()) { "Cart is empty" }
            require(idempotencyKey.length >= 6) { "Invalid idempotency key" }

            // Idempotency check using deterministic document ID
            val orderDocId = "ord_${idempotencyKey.take(64).replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}"
            val orderRef = db.collection("orders").document(orderDocId)
            val existing = orderRef.get().await()
            if (existing.exists()) {
                val existingOrder = existing.toObject(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existingOrder != null) return Result.success(existingOrder)
            }

            val first = cartItems.first()
            val total = cartItems.sumOf { it.price * it.quantity }
            val summary = cartItems.joinToString(", ") { "${it.title} x${it.quantity}" }.take(500)
            val paymentStatus = if (simulateFailure) "FAILED" else "SANDBOX_VERIFIED"
            val orderStatus = if (simulateFailure) "CANCELLED" else "PLACED"
            val txRef = if (simulateFailure) "rzp_sandbox_fail_${System.currentTimeMillis()}" else "rzp_sandbox_${System.currentTimeMillis()}"

            val payload = mapOf(
                "buyerId" to uid,
                "sellerId" to first.sellerId,
                "businessId" to first.businessId,
                "businessName" to first.sellerName.take(100),
                "deliveryPartnerId" to first.sellerId,
                "buyerName" to buyerName.trim().take(80).ifBlank { "Customer" },
                "deliveryCity" to deliveryCity.trim().take(80).ifBlank { "Srinagar" },
                "deliveryAddressSummary" to deliveryAddressSummary.trim().take(240),
                "itemsSummary" to summary,
                "totalAmount" to total,
                "paymentMethod" to paymentMethod,
                "paymentStatus" to paymentStatus,
                "idempotencyKey" to idempotencyKey.take(128),
                "transactionRef" to txRef,
                "orderStatus" to orderStatus,
                "demoOrder" to true,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            orderRef.set(payload).await()
            logAudit("SANDBOX_ORDER_$paymentStatus", "orders", orderDocId, "Method=$paymentMethod Total=$total")

            val saved = orderRef.get().await().toObject(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: OrderRecord(
                    id = orderDocId,
                    buyerId = uid,
                    sellerId = first.sellerId,
                    businessId = first.businessId,
                    businessName = first.sellerName,
                    deliveryPartnerId = first.sellerId,
                    buyerName = buyerName,
                    deliveryCity = deliveryCity,
                    deliveryAddressSummary = deliveryAddressSummary,
                    itemsSummary = summary,
                    totalAmount = total,
                    paymentMethod = paymentMethod,
                    paymentStatus = paymentStatus,
                    idempotencyKey = idempotencyKey,
                    transactionRef = txRef,
                    orderStatus = orderStatus,
                    demoOrder = true
                )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "orders")
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf("orderStatus" to newStatus, "updatedAt" to serverTs())
            ).await()
            logAudit("ORDER_STATUS_$newStatus", "orders", orderId, "Updated order status to $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }
    }

    suspend fun requestOrderRefund(orderId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf("paymentStatus" to "REFUND_REQUESTED", "updatedAt" to serverTs())
            ).await()
            logAudit("REFUND_REQUESTED", "orders", orderId, "Customer requested sandbox refund")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }
    }

    suspend fun approveSandboxRefund(orderId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf("paymentStatus" to "REFUNDED", "orderStatus" to "CANCELLED", "updatedAt" to serverTs())
            ).await()
            logAudit("SANDBOX_REFUND_APPROVED", "orders", orderId, "Sandbox refund completed")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }
    }

    // --- Bookings & Quotations ---
    fun observeCustomerBookings(uid: String): Flow<List<BookingRecord>> = flow {
        emitAll(
            db.collection("bookings")
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "bookings")
        )
    }

    fun observeProviderBookings(uid: String): Flow<List<BookingRecord>> = flow {
        emitAll(
            db.collection("bookings")
                .whereEqualTo("providerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "bookings")
        )
    }

    suspend fun createBooking(
        listing: MarketplaceListing,
        bookingType: String,
        scheduledSlot: String,
        city: String,
        notes: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("bookings").document()
            ref.set(
                mapOf(
                    "customerId" to uid,
                    "providerId" to listing.ownerId,
                    "businessId" to listing.businessId,
                    "businessName" to listing.businessName.take(100),
                    "listingId" to listing.id,
                    "listingTitle" to listing.title.take(140),
                    "bookingType" to bookingType,
                    "scheduledSlot" to scheduledSlot.trim().take(80),
                    "city" to city.trim().take(80),
                    "notes" to notes.trim().take(500),
                    "quotedAmount" to listing.price,
                    "status" to "REQUESTED",
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "bookings")
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(bookingId: String, status: String, quotedAmount: Double? = null): Result<Unit> {
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>("status" to status, "updatedAt" to serverTs())
            if (quotedAmount != null) payload["quotedAmount"] = quotedAmount.coerceAtLeast(0.0)
            db.collection("bookings").document(bookingId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "bookings/$bookingId")
            Result.failure(e)
        }
    }

    // --- Messaging ---
    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "conversations")
        )
    }

    fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, path)
        )
    }

    suspend fun startOrGetConversation(sellerId: String, title: String): Result<String> {
        return try {
            val uid = requireUserId()
            val participants = listOf(uid, sellerId).distinct()
            val finalParticipants = if (participants.size == 1) listOf(uid, "support_desk") else participants
            val convId = "conv_${uid.take(20)}_${sellerId.take(20)}"
            val ref = db.collection("conversations").document(convId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "participantIds" to finalParticipants,
                        "buyerId" to uid,
                        "sellerId" to sellerId,
                        "title" to title.take(120),
                        "lastMessage" to "Conversation started",
                        "createdAt" to serverTs(),
                        "updatedAt" to serverTs()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(conversation: Conversation, text: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val msgRef = db.collection("conversations").document(conversation.id).collection("messages").document()
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "senderId" to uid,
                    "participantIds" to conversation.participantIds,
                    "text" to text.trim().take(1000),
                    "createdAt" to serverTs()
                )
            )
            batch.update(
                db.collection("conversations").document(conversation.id),
                mapOf("lastMessage" to text.trim().take(400), "updatedAt" to serverTs())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/${conversation.id}/messages")
            Result.failure(e)
        }
    }

    // --- Support Tickets & Fraud Reporting ---
    fun observeMyTickets(uid: String): Flow<List<SupportTicket>> = flow {
        emitAll(
            db.collection("support_tickets")
                .whereEqualTo("reporterId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "support_tickets")
        )
    }

    suspend fun submitSupportTicket(ticketType: String, subject: String, description: String, targetId: String = ""): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("support_tickets").document()
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "ticketType" to ticketType,
                    "subject" to subject.trim().take(140),
                    "description" to description.trim().take(800),
                    "targetId" to targetId.take(128),
                    "status" to "OPEN",
                    "resolutionNote" to "",
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            logAudit("TICKET_SUBMITTED", "support_tickets", ref.id, "$ticketType: ${subject.take(60)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "support_tickets")
            Result.failure(e)
        }
    }

    // --- Admin Panel Operations (Only invoked when verified admin) ---
    fun observeAllBusinessesForAdmin(uid: String): Flow<List<BusinessWorkspace>> = flow {
        emitAll(
            db.collection("businesses").snapshots()
                .map { it.toObjects(BusinessWorkspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, "businesses")
        )
    }

    fun observeAllTicketsForAdmin(uid: String): Flow<List<SupportTicket>> = flow {
        emitAll(
            db.collection("support_tickets").snapshots()
                .map { it.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, "support_tickets")
        )
    }

    fun observeAllListingsForAdmin(uid: String): Flow<List<MarketplaceListing>> = flow {
        emitAll(
            db.collection("listings").snapshots()
                .map { it.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, "listings")
        )
    }

    fun observeAllUsersForAdmin(uid: String): Flow<List<UserProfile>> = flow {
        emitAll(
            db.collection("users").snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, "users")
        )
    }

    fun observeAuditLogs(uid: String, isAdminUser: Boolean): Flow<List<AuditLog>> = flow {
        val query = if (isAdminUser) {
            db.collection("audit_logs")
        } else {
            db.collection("audit_logs").whereEqualTo("actorId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "audit_logs")
        )
    }

    suspend fun adminVerifyBusiness(businessId: String, status: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("businesses").document(businessId)
                .update(mapOf("verificationStatus" to status, "updatedAt" to serverTs())).await()
            logAudit("ADMIN_BUSINESS_$status", "businesses", businessId, "Set verificationStatus=$status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId")
            Result.failure(e)
        }
    }

    suspend fun adminModerateListing(listingId: String, status: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("listings").document(listingId)
                .update(mapOf("moderationStatus" to status, "updatedAt" to serverTs())).await()
            logAudit("ADMIN_LISTING_$status", "listings", listingId, "Set moderationStatus=$status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "listings/$listingId")
            Result.failure(e)
        }
    }

    suspend fun adminResolveTicket(ticketId: String, status: String, note: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("support_tickets").document(ticketId)
                .update(mapOf("status" to status, "resolutionNote" to note.take(500), "updatedAt" to serverTs())).await()
            logAudit("ADMIN_TICKET_$status", "support_tickets", ticketId, note.take(120))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
            Result.failure(e)
        }
    }

    private suspend fun logAudit(action: String, collection: String, targetId: String, details: String) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorId" to uid,
                    "action" to action.take(80),
                    "targetCollection" to collection.take(60),
                    "targetId" to targetId.take(128),
                    "details" to details.take(400),
                    "createdAt" to serverTs()
                )
            ).await()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
        }
    }
}
