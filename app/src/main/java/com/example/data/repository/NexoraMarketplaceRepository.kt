package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BusinessWorkspace
import com.example.data.model.MarketplaceListing
import com.example.data.model.ReviewRecord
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

class NexoraMarketplaceRepository(private val db: FirebaseFirestore) {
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

    fun observeApprovedListings(uid: String): Flow<List<MarketplaceListing>> = flow {
        emitAll(
            db.collection("listings")
                .whereEqualTo("moderationStatus", "APPROVED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "listings")
        )
    }

    fun observeMyListings(uid: String): Flow<List<MarketplaceListing>> = flow {
        emitAll(
            db.collection("listings")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { it.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, "listings")
        )
    }

    fun observePublicBusinesses(uid: String): Flow<List<BusinessWorkspace>> = flow {
        emitAll(
            db.collection("businesses")
                .whereEqualTo("verificationStatus", "VERIFIED")
                .snapshots()
                .map { it.toObjects(BusinessWorkspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, "businesses")
        )
    }

    fun observeMyBusinesses(uid: String): Flow<List<BusinessWorkspace>> = flow {
        emitAll(
            db.collection("businesses")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { it.toObjects(BusinessWorkspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(uid, OperationType.LIST, "businesses")
        )
    }

    fun observeReviews(listingId: String, uid: String): Flow<List<ReviewRecord>> = flow {
        emitAll(
            db.collection("reviews")
                .whereEqualTo("listingId", listingId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReviewRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(uid, OperationType.LIST, "reviews")
        )
    }

    suspend fun registerBusiness(
        name: String,
        businessType: String,
        category: String,
        city: String,
        description: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("businesses").document()
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "name" to name.trim().take(100),
                    "businessType" to businessType,
                    "category" to category.take(60),
                    "city" to city.trim().take(80).ifBlank { "Srinagar" },
                    "description" to description.trim().take(600),
                    "verificationStatus" to "PENDING",
                    "subscriptionTier" to "FREE",
                    "demoSeed" to false,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "businesses")
            Result.failure(e)
        }
    }

    suspend fun createListing(
        business: BusinessWorkspace,
        title: String,
        description: String,
        category: String,
        listingType: String,
        price: Double,
        originalPrice: Double,
        stock: Long,
        city: String,
        unitLabel: String,
        imageKey: String = "crafts"
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("listings").document()
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "businessId" to business.id,
                    "businessName" to business.name.take(100),
                    "businessVerified" to (business.verificationStatus == "VERIFIED"),
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(800),
                    "category" to category.take(60),
                    "listingType" to listingType,
                    "price" to price.coerceAtLeast(0.0),
                    "originalPrice" to originalPrice.coerceAtLeast(price),
                    "stock" to stock.coerceAtLeast(0L),
                    "city" to city.trim().take(80),
                    "unitLabel" to unitLabel.trim().take(40).ifBlank { "Unit" },
                    "rating" to 4.8,
                    "reviewCount" to 0L,
                    "moderationStatus" to "APPROVED",
                    "demoSeed" to false,
                    "imageKey" to imageKey,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "listings")
            Result.failure(e)
        }
    }

    suspend fun updateListingStockAndPrice(listingId: String, price: Double, stock: Long): Result<Unit> {
        return try {
            requireUserId()
            db.collection("listings").document(listingId).update(
                mapOf(
                    "price" to price.coerceAtLeast(0.0),
                    "stock" to stock.coerceAtLeast(0L),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "listings/$listingId")
            Result.failure(e)
        }
    }

    suspend fun addReview(listing: MarketplaceListing, authorName: String, rating: Long, comment: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("reviews").document()
            ref.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to authorName.trim().take(80).ifBlank { "Customer" },
                    "listingId" to listing.id,
                    "businessId" to listing.businessId,
                    "rating" to rating.coerceIn(1L, 5L),
                    "comment" to comment.trim().take(500),
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reviews")
            Result.failure(e)
        }
    }

    suspend fun seedDemoCatalogIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val existing = db.collection("listings")
                .whereEqualTo("moderationStatus", "APPROVED")
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) return Result.success(Unit)

            val demoBusinesses = listOf(
                Triple("demo_biz_kashmir_crafts_$uid", "Pampore Saffron & Walnut Co.", "RETAIL_SHOP") to ("Local products" to "Srinagar"),
                Triple("demo_biz_chinar_mart_$uid", "Chinar Fresh Mart", "RETAIL_SHOP") to ("Groceries" to "Srinagar"),
                Triple("demo_biz_alpine_build_$uid", "Alpine Build & Contractors", "CONTRACTOR") to ("Construction materials" to "Anantnag"),
                Triple("demo_biz_dal_tech_$uid", "Dal Digital & Home Care", "SERVICE_PROVIDER") to ("Home services" to "Baramulla")
            )

            val bizBatch = db.batch()
            demoBusinesses.forEach { (idNameType, catCity) ->
                val (bizId, bizName, bizType) = idNameType
                val (cat, city) = catCity
                bizBatch.set(
                    db.collection("businesses").document(bizId),
                    mapOf(
                        "ownerId" to uid,
                        "name" to bizName,
                        "businessType" to bizType,
                        "category" to cat,
                        "city" to city,
                        "description" to "Demo showcase workspace for $bizName serving $city & pan-India.",
                        "verificationStatus" to "PENDING",
                        "subscriptionTier" to "PRO",
                        "demoSeed" to true,
                        "createdAt" to serverTs(),
                        "updatedAt" to serverTs()
                    )
                )
            }
            bizBatch.commit().await()

            data class SeedItem(
                val id: String,
                val bizId: String,
                val bizName: String,
                val title: String,
                val desc: String,
                val cat: String,
                val type: String,
                val price: Double,
                val orig: Double,
                val stock: Long,
                val city: String,
                val unit: String,
                val img: String
            )

            val items = listOf(
                SeedItem("demo_list_1_$uid", "demo_biz_kashmir_crafts_$uid", "Pampore Saffron & Walnut Co.", "Mongra Kashmiri Saffron (5g)", "Pure Grade-A1 GI-tagged Pampore saffron threads sealed in glass jar.", "Local products", "PRODUCT", 1350.0, 1650.0, 42L, "Srinagar", "5g Jar", "crafts"),
                SeedItem("demo_list_2_$uid", "demo_biz_kashmir_crafts_$uid", "Pampore Saffron & Walnut Co.", "Hand-Carved Walnut Wood Box", "Traditional Kashmiri floral-carved walnut wood keepsake & jewelry box.", "Local products", "PRODUCT", 2490.0, 2990.0, 15L, "Srinagar", "Piece", "crafts"),
                SeedItem("demo_list_3_$uid", "demo_biz_chinar_mart_$uid", "Chinar Fresh Mart", "Kashmiri Kahwa & Almond Bundle", "Artisanal green tea blend with cardamom, cinnamon, and Mamra almonds.", "Food and daily essentials", "PRODUCT", 680.0, 820.0, 65L, "Srinagar", "500g Pack", "hero"),
                SeedItem("demo_list_4_$uid", "demo_biz_chinar_mart_$uid", "Chinar Fresh Mart", "Daily Valley Grocery Essentials Kit", "10kg Basmati rice, mustard oil, Kashmiri red chilli, and lentils.", "Groceries", "PRODUCT", 1450.0, 1700.0, 30L, "Jammu", "Family Kit", "hero"),
                SeedItem("demo_list_5_$uid", "demo_biz_alpine_build_$uid", "Alpine Build & Contractors", "Deodar Timber & Insulation Quote", "Site survey, winterization insulation, and structural carpentry estimate.", "Construction materials", "SERVICE", 499.0, 750.0, 99L, "Anantnag", "Site Visit", "ecosystem"),
                SeedItem("demo_list_6_$uid", "demo_biz_dal_tech_$uid", "Dal Digital & Home Care", "Smart Inverter & Solar Servicing", "Certified technician inspection for home inverters, wiring, and solar backup.", "Home services", "SERVICE", 799.0, 999.0, 50L, "Baramulla", "Visit", "ecosystem"),
                SeedItem("demo_list_7_$uid", "demo_biz_dal_tech_$uid", "Dal Digital & Home Care", "Wi-Fi 6 Mesh & Smart POS Kit", "Dual-band commercial router with GST billing tablet setup for shopkeepers.", "Electronics", "PRODUCT", 6499.0, 7999.0, 12L, "Srinagar", "Bundle", "ecosystem"),
                SeedItem("demo_list_8_$uid", "demo_biz_kashmir_crafts_$uid", "Pampore Saffron & Walnut Co.", "Kani Woollen Winter Shawl", "Soft handloom-woven wool shawl with traditional paisley border.", "Clothing", "PRODUCT", 3850.0, 4500.0, 9L, "Srinagar", "Shawl", "crafts")
            )

            val listBatch = db.batch()
            items.forEach { item ->
                listBatch.set(
                    db.collection("listings").document(item.id),
                    mapOf(
                        "ownerId" to uid,
                        "businessId" to item.bizId,
                        "businessName" to item.bizName,
                        "businessVerified" to false,
                        "title" to item.title,
                        "description" to item.desc,
                        "category" to item.cat,
                        "listingType" to item.type,
                        "price" to item.price,
                        "originalPrice" to item.orig,
                        "stock" to item.stock,
                        "city" to item.city,
                        "unitLabel" to item.unit,
                        "rating" to 4.8,
                        "reviewCount" to 12L,
                        "moderationStatus" to "APPROVED",
                        "demoSeed" to true,
                        "imageKey" to item.img,
                        "createdAt" to serverTs(),
                        "updatedAt" to serverTs()
                    )
                )
            }
            listBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "listings/seed")
            Result.failure(e)
        }
    }
}
