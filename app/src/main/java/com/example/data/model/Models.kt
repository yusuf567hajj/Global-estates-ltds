package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val phone: String? = null,
    val role: String = "customer", // customer, owner, agent
    val country: String = "Kenya",
    val subscriptionPlanId: String = "free", // free, basic, pro, agency
    val subscriptionStatus: String = "active",
    val subscriptionStartAt: Timestamp? = null,
    val subscriptionExpiresAt: Timestamp? = null,
    val preferredLanguage: String = "English",
    val preferredCurrency: String = "KSh",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun greetingName(): String {
        if (displayName.isNotBlank()) return displayName
        return email.substringBefore("@").ifBlank { "Member" }
    }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.ifBlank { email.substringBefore("@").ifBlank { "Member" } },
        "email" to email,
        "photoUrl" to photoUrl?.takeIf { it.isNotBlank() },
        "phone" to phone?.takeIf { it.isNotBlank() },
        "role" to role,
        "country" to country,
        "subscriptionPlanId" to "free",
        "subscriptionStatus" to "active",
        "preferredLanguage" to preferredLanguage,
        "preferredCurrency" to preferredCurrency,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Property(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val hostName: String = "",
    val hostRole: String = "owner",
    val title: String = "",
    val description: String = "",
    val propertyType: String = "House",
    val category: String = "Rent",
    val country: String = "Kenya",
    val city: String = "",
    val location: String = "",
    val address: String? = null,
    val bedrooms: Long = 0L,
    val bathrooms: Long = 0L,
    val guests: Long = 1L,
    val size: Double = 0.0,
    val sizeUnit: String = "sqm",
    val price: Double = 0.0,
    val currency: String = "KSh",
    val amenities: List<String> = emptyList(),
    val imageUrls: List<String> = emptyList(),
    val coverImageUrl: String = "",
    val status: String = "published",
    val promotionPlan: String = "none",
    val promotionStatus: String = "none",
    val promotionExpiresAt: Timestamp? = null,
    val latitude: Double = -1.2921,
    val longitude: Double = 36.8219,
    val landTenure: String? = null,
    val landTitleRef: String? = null,
    val landRoadAccess: String? = null,
    val landUtilities: String? = null,
    val landBoundaryGeoJson: String? = null,
    val demoListing: Boolean = false,
    val viewsCount: Long = 0L,
    val enquiriesCount: Long = 0L,
    val bookingsCount: Long = 0L,
    val favoritesCount: Long = 0L,
    val ratingAvg: Double = 0.0,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "ownerId" to ownerUid,
        "hostName" to hostName.ifBlank { "Verified Host" },
        "hostRole" to hostRole.ifBlank { "owner" },
        "title" to title.trim(),
        "description" to description.trim(),
        "propertyType" to propertyType,
        "category" to category,
        "country" to country,
        "city" to city.trim(),
        "location" to location.trim(),
        "address" to address?.trim()?.takeIf { it.isNotBlank() },
        "bedrooms" to bedrooms,
        "bathrooms" to bathrooms,
        "guests" to guests,
        "size" to size,
        "sizeUnit" to sizeUnit,
        "price" to price,
        "currency" to currency,
        "amenities" to amenities.take(25),
        "imageUrls" to imageUrls.take(12),
        "coverImageUrl" to (coverImageUrl.ifBlank { imageUrls.firstOrNull().orEmpty() }),
        "status" to status,
        "promotionPlan" to "none",
        "promotionStatus" to "none",
        "latitude" to latitude,
        "longitude" to longitude,
        "landTenure" to landTenure?.trim()?.takeIf { it.isNotBlank() },
        "landTitleRef" to landTitleRef?.trim()?.takeIf { it.isNotBlank() },
        "landRoadAccess" to landRoadAccess?.trim()?.takeIf { it.isNotBlank() },
        "landUtilities" to landUtilities?.trim()?.takeIf { it.isNotBlank() },
        "landBoundaryGeoJson" to landBoundaryGeoJson?.trim()?.takeIf { it.isNotBlank() },
        "demoListing" to demoListing,
        "viewsCount" to 0L,
        "enquiriesCount" to 0L,
        "bookingsCount" to 0L,
        "favoritesCount" to 0L,
        "ratingAvg" to 0.0,
        "reviewCount" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class AvailabilityBlock(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val ownerId: String = "",
    val createdBy: String = "",
    val startDateEpoch: Long = 0L,
    val endDateEpoch: Long = 0L,
    val reason: String = "owner_blocked",
    val bookingId: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "propertyId" to propertyId,
        "ownerId" to ownerId,
        "createdBy" to createdBy,
        "startDateEpoch" to startDateEpoch,
        "endDateEpoch" to endDateEpoch,
        "reason" to reason,
        "bookingId" to bookingId?.takeIf { it.isNotBlank() },
        "note" to note?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Favorite(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val propertyCity: String = "",
    val propertyCountry: String = "",
    val propertyCategory: String = "",
    val propertyPrice: Double = 0.0,
    val propertyCurrency: String = "KSh",
    val coverImage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "propertyId" to propertyId,
        "propertyTitle" to propertyTitle,
        "propertyCity" to propertyCity,
        "propertyCountry" to propertyCountry,
        "propertyCategory" to propertyCategory,
        "propertyPrice" to propertyPrice,
        "propertyCurrency" to propertyCurrency,
        "coverImage" to coverImage,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val propertyCategory: String = "",
    val propertyCoverImage: String = "",
    val guestId: String = "",
    val guestName: String = "",
    val guestEmail: String = "",
    val ownerId: String = "",
    val hostName: String = "",
    val checkInEpoch: Long = 0L,
    val checkOutEpoch: Long = 0L,
    val nights: Long = 1L,
    val guestsCount: Long = 1L,
    val nightlyPrice: Double = 0.0,
    val serviceFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val currency: String = "KSh",
    val commissionRate: Double = 10.0,
    val commissionAmount: Double = 0.0,
    val hostPayout: Double = 0.0,
    val status: String = "pending",
    val paymentStatus: String = "pending",
    val paymentId: String? = null,
    val demoBooking: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "propertyId" to propertyId,
        "propertyTitle" to propertyTitle,
        "propertyCategory" to propertyCategory,
        "propertyCoverImage" to propertyCoverImage,
        "guestId" to guestId,
        "guestName" to guestName,
        "guestEmail" to guestEmail,
        "ownerId" to ownerId,
        "hostName" to hostName,
        "checkInEpoch" to checkInEpoch,
        "checkOutEpoch" to checkOutEpoch,
        "nights" to nights,
        "guestsCount" to guestsCount,
        "nightlyPrice" to nightlyPrice,
        "serviceFee" to serviceFee,
        "totalAmount" to totalAmount,
        "currency" to currency,
        "commissionRate" to commissionRate,
        "commissionAmount" to commissionAmount,
        "hostPayout" to hostPayout,
        "status" to "pending",
        "paymentStatus" to "pending",
        "paymentId" to paymentId?.takeIf { it.isNotBlank() },
        "demoBooking" to demoBooking,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val bookingId: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val ownerId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val moderationStatus: String = "approved",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "propertyId" to propertyId,
        "bookingId" to bookingId,
        "reviewerId" to reviewerId,
        "reviewerName" to reviewerName,
        "ownerId" to ownerId,
        "rating" to rating,
        "comment" to comment.trim(),
        "moderationStatus" to "approved",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Inquiry(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val propertyCategory: String = "",
    val ownerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderEmail: String = "",
    val senderPhone: String = "",
    val message: String = "",
    val source: String = "property_detail",
    val inboxStatus: String = "new",
    val leadStatus: String = "new",
    val ownerReply: String? = null,
    val referralFeeAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "propertyId" to propertyId,
        "propertyTitle" to propertyTitle,
        "propertyCategory" to propertyCategory,
        "ownerId" to ownerId,
        "senderId" to senderId,
        "senderName" to senderName.trim(),
        "senderEmail" to senderEmail.trim(),
        "senderPhone" to senderPhone.trim(),
        "message" to message.trim(),
        "source" to source,
        "inboxStatus" to "new",
        "leadStatus" to "new",
        "ownerReply" to ownerReply?.takeIf { it.isNotBlank() },
        "referralFeeAmount" to 0.0,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerId: String? = null,
    val propertyId: String? = null,
    val propertyTitle: String? = null,
    val bookingId: String? = null,
    val paymentType: String = "booking",
    val planId: String? = null,
    val amount: Double = 0.0,
    val currency: String = "KSh",
    val platformFee: Double = 0.0,
    val hostPayout: Double = 0.0,
    val provider: String = "stripe",
    val sessionId: String = "",
    val transactionRef: String = "",
    val idempotencyKey: String = "",
    val status: String = "pending",
    val refundReason: String? = null,
    val refundedByAdminId: String? = null,
    val demoPayment: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "ownerId" to ownerId?.takeIf { it.isNotBlank() },
        "propertyId" to propertyId?.takeIf { it.isNotBlank() },
        "propertyTitle" to propertyTitle?.takeIf { it.isNotBlank() },
        "bookingId" to bookingId?.takeIf { it.isNotBlank() },
        "paymentType" to paymentType,
        "planId" to planId?.takeIf { it.isNotBlank() },
        "amount" to amount,
        "currency" to currency,
        "platformFee" to platformFee,
        "hostPayout" to hostPayout,
        "provider" to provider,
        "sessionId" to sessionId,
        "transactionRef" to transactionRef,
        "idempotencyKey" to idempotencyKey,
        "status" to status,
        "refundReason" to refundReason?.takeIf { it.isNotBlank() },
        "refundedByAdminId" to refundedByAdminId?.takeIf { it.isNotBlank() },
        "demoPayment" to demoPayment,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Payout(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val paymentId: String = "",
    val hostId: String = "",
    val guestId: String = "",
    val amount: Double = 0.0,
    val currency: String = "KSh",
    val status: String = "pending",
    val stripeTransferId: String? = null,
    val demoPayout: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "bookingId" to bookingId,
        "paymentId" to paymentId,
        "hostId" to hostId,
        "guestId" to guestId,
        "amount" to amount,
        "currency" to currency,
        "status" to status,
        "stripeTransferId" to stripeTransferId?.takeIf { it.isNotBlank() },
        "demoPayout" to demoPayout,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class MonetizationSettings(
    @DocumentId val id: String = "global",
    val commissionPercent: Double = 10.0,
    val featuredPrice: Double = 500.0,
    val featuredDays: Long = 14L,
    val featuredActive: Boolean = true,
    val premiumPrice: Double = 1000.0,
    val premiumDays: Long = 30L,
    val premiumActive: Boolean = true,
    val topPlacementPrice: Double = 2500.0,
    val topPlacementDays: Long = 30L,
    val topPlacementActive: Boolean = true,
    val freePrice: Double = 0.0,
    val freeListingLimit: Long = 1L,
    val freeFeaturedLimit: Long = 0L,
    val basicPrice: Double = 2000.0,
    val basicListingLimit: Long = 10L,
    val basicFeaturedLimit: Long = 1L,
    val proPrice: Double = 5000.0,
    val proListingLimit: Long = 50L,
    val proFeaturedLimit: Long = 5L,
    val agencyPrice: Double = 10000.0,
    val agencyListingLimit: Long = 200L,
    val agencyFeaturedLimit: Long = 20L,
    val currency: String = "KSh",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "commissionPercent" to commissionPercent,
        "featuredPrice" to featuredPrice,
        "featuredDays" to featuredDays,
        "featuredActive" to featuredActive,
        "premiumPrice" to premiumPrice,
        "premiumDays" to premiumDays,
        "premiumActive" to premiumActive,
        "topPlacementPrice" to topPlacementPrice,
        "topPlacementDays" to topPlacementDays,
        "topPlacementActive" to topPlacementActive,
        "freePrice" to freePrice,
        "freeListingLimit" to freeListingLimit,
        "freeFeaturedLimit" to freeFeaturedLimit,
        "basicPrice" to basicPrice,
        "basicListingLimit" to basicListingLimit,
        "basicFeaturedLimit" to basicFeaturedLimit,
        "proPrice" to proPrice,
        "proListingLimit" to proListingLimit,
        "proFeaturedLimit" to proFeaturedLimit,
        "agencyPrice" to agencyPrice,
        "agencyListingLimit" to agencyListingLimit,
        "agencyFeaturedLimit" to agencyFeaturedLimit,
        "currency" to currency,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ReferralFee(
    @DocumentId val id: String = "",
    val leadId: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val customerName: String = "",
    val amount: Double = 0.0,
    val currency: String = "KSh",
    val status: String = "pending",
    val notes: String? = null,
    val paidAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "leadId" to leadId,
        "propertyId" to propertyId,
        "propertyTitle" to propertyTitle,
        "ownerId" to ownerId,
        "ownerName" to ownerName,
        "customerName" to customerName,
        "amount" to amount,
        "currency" to currency,
        "status" to status,
        "notes" to notes?.takeIf { it.isNotBlank() },
        "paidAt" to paidAt,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorId: String = "",
    val type: String = "",
    val title: String = "",
    val body: String = "",
    val targetId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "actorId" to actorId,
        "type" to type,
        "title" to title,
        "body" to body,
        "targetId" to targetId?.takeIf { it.isNotBlank() },
        "read" to false,
        "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

data class SubscriptionPlanInfo(
    val id: String,
    val name: String,
    val price: Double,
    val currency: String,
    val listingLimit: Int,
    val featuredLimit: Int,
    val analyticsAccess: Boolean,
    val features: List<String>
)

data class PromotionPlanInfo(
    val id: String,
    val name: String,
    val price: Double,
    val days: Long,
    val active: Boolean,
    val currency: String,
    val benefits: List<String>
)
