package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppNotification
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.FavoriteItem
import com.example.data.model.MarketplaceListing
import com.example.data.model.OfflineDraft
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.cleanForFirestore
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

class NexoraUserRepository(private val db: FirebaseFirestore) {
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

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(defaultLang: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val docRef = db.collection("users").document(uid)
        return try {
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Nexora User"),
                    "email" to (user.email ?: ""),
                    "phone" to (user.phoneNumber ?: ""),
                    "city" to "Srinagar",
                    "activeRole" to UserRole.CUSTOMER.key,
                    "roles" to listOf(UserRole.CUSTOMER.key),
                    "language" to defaultLang,
                    "onboardingCompleted" to false,
                    "consentAccepted" to true,
                    "offlineDraftsEnabled" to true,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                ).cleanForFirestore()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        phone: String,
        city: String,
        roles: List<String>,
        activeRole: String,
        language: String,
        onboardingCompleted: Boolean,
        consentAccepted: Boolean,
        offlineDraftsEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        return try {
            val safeRoles = roles.filter { it != UserRole.ADMIN.key }.ifEmpty { listOf(UserRole.CUSTOMER.key) }
            val safeActive = if (activeRole == UserRole.ADMIN.key) UserRole.CUSTOMER.key else activeRole
            docRef.update(
                mapOf(
                    "displayName" to displayName.trim().take(80).ifBlank { "Nexora User" },
                    "phone" to phone.trim().take(30),
                    "city" to city.trim().take(80).ifBlank { "Srinagar" },
                    "roles" to safeRoles,
                    "activeRole" to safeActive,
                    "language" to language,
                    "onboardingCompleted" to onboardingCompleted,
                    "consentAccepted" to consentAccepted,
                    "offlineDraftsEnabled" to offlineDraftsEnabled,
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun switchActiveRole(role: UserRole): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            val currentRoles = (snap.get("roles") as? List<*>)?.mapNotNull { it as? String }?.toMutableList()
                ?: mutableListOf(UserRole.CUSTOMER.key)
            if (role == UserRole.ADMIN) {
                return Result.success(Unit)
            }
            if (!currentRoles.contains(role.key)) {
                currentRoles.add(role.key)
            }
            docRef.update(
                mapOf(
                    "roles" to currentRoles.filter { it != UserRole.ADMIN.key }.distinct(),
                    "activeRole" to role.key,
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(languageCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docRef = db.collection("users").document(uid)
        return try {
            docRef.update(mapOf("language" to languageCode, "updatedAt" to serverTs())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeAddresses(uid: String): Flow<List<DeliveryAddress>> = flow {
        val path = "users/$uid/addresses"
        emitAll(
            db.collection("users").document(uid).collection("addresses")
                .snapshots()
                .map { it.toObjects(DeliveryAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, path)
        )
    }

    suspend fun addAddress(label: String, recipient: String, phone: String, street: String, city: String, pincode: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("addresses").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "label" to label.trim().take(40).ifBlank { "Home" },
                    "recipientName" to recipient.trim().take(80).ifBlank { "Customer" },
                    "phone" to phone.trim().take(30),
                    "street" to street.trim().take(200),
                    "city" to city.trim().take(80),
                    "pincode" to pincode.trim().take(12),
                    "defaultAddress" to true,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/addresses")
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/addresses/$addressId")
            Result.failure(e)
        }
    }

    fun observeCart(uid: String): Flow<List<CartItem>> = flow {
        val path = "users/$uid/cart"
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { it.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, path)
        )
    }

    suspend fun addToCart(listing: MarketplaceListing, quantity: Long = 1L): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("cart").document(listing.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val prevQty = (existing.getLong("quantity") ?: 1L)
                docRef.update(
                    mapOf(
                        "quantity" to (prevQty + quantity).coerceAtMost(99L),
                        "price" to listing.price,
                        "updatedAt" to serverTs()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "listingId" to listing.id,
                        "businessId" to listing.businessId,
                        "sellerId" to listing.ownerId,
                        "sellerName" to listing.businessName.take(100),
                        "title" to listing.title.take(140),
                        "category" to listing.category.take(60),
                        "price" to listing.price,
                        "quantity" to quantity.coerceIn(1L, 99L),
                        "listingType" to listing.listingType,
                        "imageKey" to listing.imageKey,
                        "createdAt" to serverTs(),
                        "updatedAt" to serverTs()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/cart")
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(itemId: String, newQty: Long): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("cart").document(itemId)
            if (newQty <= 0L) {
                ref.delete().await()
            } else {
                ref.update(mapOf("quantity" to newQty.coerceAtMost(99L), "updatedAt" to serverTs())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/cart/$itemId")
            Result.failure(e)
        }
    }

    suspend fun clearCart(itemIds: List<String>): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            itemIds.forEach { id ->
                batch.delete(db.collection("users").document(uid).collection("cart").document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/cart")
            Result.failure(e)
        }
    }

    fun observeFavorites(uid: String): Flow<List<FavoriteItem>> = flow {
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { it.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, path)
        )
    }

    suspend fun toggleFavorite(listing: MarketplaceListing, isCurrentlyFavorite: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("favorites").document(listing.id)
            if (isCurrentlyFavorite) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "listingId" to listing.id,
                        "title" to listing.title.take(140),
                        "category" to listing.category.take(60),
                        "price" to listing.price,
                        "sellerName" to listing.businessName.take(100),
                        "createdAt" to serverTs()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/favorites")
            Result.failure(e)
        }
    }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, path)
        )
    }

    suspend fun addNotification(title: String, body: String, type: String, referenceId: String = ""): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(120),
                    "body" to body.take(400),
                    "type" to type.take(40),
                    "unread" to true,
                    "referenceId" to referenceId.take(128),
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/notifications")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update(mapOf("unread" to false, "updatedAt" to serverTs())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/notifications/$notificationId")
            Result.failure(e)
        }
    }

    fun observeOfflineDrafts(uid: String): Flow<List<OfflineDraft>> = flow {
        val path = "users/$uid/offline_drafts"
        emitAll(
            db.collection("users").document(uid).collection("offline_drafts")
                .snapshots()
                .map { it.toObjects(OfflineDraft::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveOfflineDraft(draftType: String, title: String, summary: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("offline_drafts").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "draftType" to draftType.take(40),
                    "title" to title.take(120),
                    "payloadSummary" to summary.take(500),
                    "synced" to true,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/offline_drafts")
            Result.failure(e)
        }
    }
}
