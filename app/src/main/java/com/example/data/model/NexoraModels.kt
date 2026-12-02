package com.example.data.model

import androidx.annotation.Keep
import com.example.i18n.NexoraStrings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val key: String) {
    CUSTOMER("CUSTOMER"),
    BUSINESS_OWNER("BUSINESS_OWNER"),
    SHOPKEEPER("SHOPKEEPER"),
    CONTRACTOR("CONTRACTOR"),
    SERVICE_PROVIDER("SERVICE_PROVIDER"),
    DELIVERY_PARTNER("DELIVERY_PARTNER"),
    ADMIN("ADMIN");

    fun label(s: NexoraStrings): String = when (this) {
        CUSTOMER -> s.roleCustomer
        BUSINESS_OWNER -> s.roleBusinessOwner
        SHOPKEEPER -> s.roleShopkeeper
        CONTRACTOR -> s.roleContractor
        SERVICE_PROVIDER -> s.roleServiceProvider
        DELIVERY_PARTNER -> s.roleDeliveryPartner
        ADMIN -> s.roleAdmin
    }

    val isBusinessSuiteRole: Boolean
        get() = this == BUSINESS_OWNER || this == SHOPKEEPER || this == CONTRACTOR || this == SERVICE_PROVIDER

    companion object {
        fun fromKey(key: String?): UserRole =
            entries.firstOrNull { it.key == key } ?: CUSTOMER
    }
}

enum class MarketplaceCategory(val key: String, val enLabel: String, val hiLabel: String, val urLabel: String) {
    ALL("ALL", "All", "सभी", "تمام"),
    GROCERIES("Groceries", "Groceries", "किराना", "گروسری"),
    ELECTRONICS("Electronics", "Electronics", "इलेक्ट्रॉनिक्स", "الیکٹرانکس"),
    CLOTHING("Clothing", "Clothing", "कपड़े", "ملبوسات"),
    CONSTRUCTION("Construction materials", "Construction", "निर्माण सामग्री", "تعمیراتی سامان"),
    PROFESSIONAL("Professional services", "Professional", "पेशेवर सेवाएं", "پیشہ ورانہ خدمات"),
    HOME_SERVICES("Home services", "Home Services", "घरेलू सेवाएं", "گھریلو خدمات"),
    EDUCATION("Education", "Education", "शिक्षा", "تعلیم"),
    LOCAL_PRODUCTS("Local products", "Local Kashmir", "स्थानीय उत्पाद", "مقامی کشمیری"),
    FOOD("Food and daily essentials", "Food & Daily", "भोजन और दैनिक", "خوراک اور ضروریات"),
    OTHER("Other", "Other", "अन्य", "دیگر");

    fun localizedLabel(langCode: String): String = when (langCode) {
        "HI" -> hiLabel
        "UR" -> urLabel
        else -> enLabel
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val city: String = "Srinagar",
    val activeRole: String = UserRole.CUSTOMER.key,
    val roles: List<String> = listOf(UserRole.CUSTOMER.key),
    val language: String = "EN",
    val onboardingCompleted: Boolean = false,
    val consentAccepted: Boolean = false,
    val offlineDraftsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val phone: String = "",
    val street: String = "",
    val city: String = "Srinagar",
    val pincode: String = "190001",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listingId: String = "",
    val businessId: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val title: String = "",
    val category: String = "",
    val price: Double = 0.0,
    val quantity: Long = 1L,
    val listingType: String = "PRODUCT",
    val imageKey: String = "crafts",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listingId: String = "",
    val title: String = "",
    val category: String = "",
    val price: Double = 0.0,
    val sellerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "INFO",
    val unread: Boolean = true,
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OfflineDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val draftType: String = "QUOTE",
    val title: String = "",
    val payloadSummary: String = "",
    val synced: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BusinessWorkspace(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val businessType: String = "RETAIL_SHOP",
    val category: String = "Local products",
    val city: String = "Srinagar",
    val description: String = "",
    val verificationStatus: String = "PENDING",
    val subscriptionTier: String = "FREE",
    val demoSeed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BusinessRecord(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val businessId: String = "",
    val recordType: String = "EXPENSE",
    val title: String = "",
    val subtitle: String = "",
    val amount: Double = 0.0,
    val status: String = "OPEN",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val businessVerified: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: String = "Local products",
    val listingType: String = "PRODUCT",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val stock: Long = 0L,
    val city: String = "Srinagar",
    val unitLabel: String = "Unit",
    val rating: Double = 4.8,
    val reviewCount: Long = 0L,
    val moderationStatus: String = "APPROVED",
    val demoSeed: Boolean = false,
    val imageKey: String = "crafts",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val buyerId: String = "",
    val sellerId: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val deliveryPartnerId: String = "",
    val buyerName: String = "",
    val deliveryCity: String = "Srinagar",
    val deliveryAddressSummary: String = "",
    val itemsSummary: String = "",
    val totalAmount: Double = 0.0,
    val paymentMethod: String = "UPI",
    val paymentStatus: String = "SANDBOX_VERIFIED",
    val idempotencyKey: String = "",
    val transactionRef: String = "",
    val orderStatus: String = "PLACED",
    val demoOrder: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookingRecord(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val providerId: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val bookingType: String = "APPOINTMENT",
    val scheduledSlot: String = "",
    val city: String = "Srinagar",
    val notes: String = "",
    val quotedAmount: Double = 0.0,
    val status: String = "REQUESTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val buyerId: String = "",
    val sellerId: String = "",
    val title: String = "",
    val lastMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReviewRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val listingId: String = "",
    val businessId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val ticketType: String = "SUPPORT",
    val subject: String = "",
    val description: String = "",
    val targetId: String = "",
    val status: String = "OPEN",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun Map<String, Any?>.cleanForFirestore(): Map<String, Any> {
    val result = mutableMapOf<String, Any>()
    for ((k, v) in this) {
        if (v != null) result[k] = v
    }
    return result
}

fun serverTs(): Any = FieldValue.serverTimestamp()
