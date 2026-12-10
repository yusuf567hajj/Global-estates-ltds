package com.example.core

import com.example.data.model.AvailabilityBlock
import com.example.data.model.MonetizationSettings
import com.example.data.model.Property
import com.example.data.model.SubscriptionPlanInfo
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

data class BookingBreakdown(
    val nights: Long,
    val nightlyPrice: Double,
    val baseAmount: Double,
    val serviceFee: Double,
    val totalAmount: Double,
    val commissionPercent: Double,
    val commissionAmount: Double,
    val hostPayout: Double
)

enum class SortOption(val label: String) {
    FEATURED_FIRST("Featured First"),
    NEWEST("Newest"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low"),
    MOST_VIEWED("Most Viewed"),
    MOST_POPULAR("Most Popular")
}

object BusinessEngine {

    /**
     * Returns the effective active promotion plan for ranking, expiring automatically when
     * promotionExpiresAt is in the past without mutating the underlying property permanently.
     */
    fun effectivePromotionRank(property: Property, nowEpochMillis: Long = System.currentTimeMillis()): Int {
        if (property.promotionStatus != "active") return 0
        val expiresMillis = property.promotionExpiresAt?.toDate()?.time
        if (expiresMillis != null && expiresMillis <= nowEpochMillis) return 0
        return when (property.promotionPlan) {
            "top_placement" -> 3
            "premium" -> 2
            "featured" -> 1
            else -> 0
        }
    }

    fun effectivePromotionLabel(property: Property, nowEpochMillis: Long = System.currentTimeMillis()): String? {
        return when (effectivePromotionRank(property, nowEpochMillis)) {
            3 -> "Top Placement"
            2 -> "Premium"
            1 -> "Featured"
            else -> null
        }
    }

    /**
     * Checks if a requested [checkInEpoch, checkOutEpoch) date range overlaps any existing block.
     */
    fun hasDateOverlap(
        checkInEpochSec: Long,
        checkOutEpochSec: Long,
        blocks: List<AvailabilityBlock>
    ): Boolean {
        if (checkOutEpochSec <= checkInEpochSec) return true
        return blocks.any { block ->
            checkInEpochSec < block.endDateEpoch && checkOutEpochSec > block.startDateEpoch
        }
    }

    /**
     * Calculates booking totals and Global Estates commission.
     * Vacation & Outings incur the configured commissionPercent (default 10%).
     */
    fun calculateBookingBreakdown(
        nightlyPrice: Double,
        nights: Long,
        category: String,
        commissionPercent: Double,
        additionalServiceFee: Double = 0.0
    ): BookingBreakdown {
        val safeNights = nights.coerceAtLeast(1L)
        val safeNightly = nightlyPrice.coerceAtLeast(0.0)
        val baseAmount = safeNights * safeNightly
        val safeServiceFee = additionalServiceFee.coerceAtLeast(0.0)
        val total = baseAmount + safeServiceFee
        val appliesCommission = category.equals("Vacation", ignoreCase = true) ||
            category.equals("Outings", ignoreCase = true)
        val effectiveRate = if (appliesCommission) commissionPercent.coerceIn(0.0, 50.0) else 0.0
        val commission = ((total * (effectiveRate / 100.0)) * 100.0).roundToLong() / 100.0
        val payout = ((total - commission) * 100.0).roundToLong() / 100.0
        return BookingBreakdown(
            nights = safeNights,
            nightlyPrice = safeNightly,
            baseAmount = baseAmount,
            serviceFee = safeServiceFee,
            totalAmount = total,
            commissionPercent = effectiveRate,
            commissionAmount = commission,
            hostPayout = payout.coerceAtLeast(0.0)
        )
    }

    fun subscriptionPlansFromSettings(settings: MonetizationSettings): List<SubscriptionPlanInfo> = listOf(
        SubscriptionPlanInfo(
            id = "free",
            name = "Free",
            price = settings.freePrice,
            currency = settings.currency,
            listingLimit = settings.freeListingLimit.toInt(),
            featuredLimit = settings.freeFeaturedLimit.toInt(),
            analyticsAccess = false,
            features = listOf(
                "${settings.freeListingLimit} active listing",
                "Basic owner dashboard",
                "Basic enquiries inbox"
            )
        ),
        SubscriptionPlanInfo(
            id = "basic",
            name = "Basic",
            price = settings.basicPrice,
            currency = settings.currency,
            listingLimit = settings.basicListingLimit.toInt(),
            featuredLimit = settings.basicFeaturedLimit.toInt(),
            analyticsAccess = true,
            features = listOf(
                "Up to ${settings.basicListingLimit} listings",
                "${settings.basicFeaturedLimit} featured slot",
                "Performance analytics"
            )
        ),
        SubscriptionPlanInfo(
            id = "pro",
            name = "Pro",
            price = settings.proPrice,
            currency = settings.currency,
            listingLimit = settings.proListingLimit.toInt(),
            featuredLimit = settings.proFeaturedLimit.toInt(),
            analyticsAccess = true,
            features = listOf(
                "Up to ${settings.proListingLimit} listings",
                "Up to ${settings.proFeaturedLimit} featured listings",
                "Advanced analytics & Lead CRM"
            )
        ),
        SubscriptionPlanInfo(
            id = "agency",
            name = "Agency",
            price = settings.agencyPrice,
            currency = settings.currency,
            listingLimit = settings.agencyListingLimit.toInt(),
            featuredLimit = settings.agencyFeaturedLimit.toInt(),
            analyticsAccess = true,
            features = listOf(
                "Up to ${settings.agencyListingLimit} listings",
                "Up to ${settings.agencyFeaturedLimit} featured listings",
                "Agency tools & priority placement"
            )
        )
    )

    fun listingLimitForPlan(planId: String, settings: MonetizationSettings): Int = when (planId) {
        "basic" -> settings.basicListingLimit.toInt()
        "pro" -> settings.proListingLimit.toInt()
        "agency" -> settings.agencyListingLimit.toInt()
        else -> settings.freeListingLimit.toInt()
    }

    fun featuredLimitForPlan(planId: String, settings: MonetizationSettings): Int = when (planId) {
        "basic" -> settings.basicFeaturedLimit.toInt()
        "pro" -> settings.proFeaturedLimit.toInt()
        "agency" -> settings.agencyFeaturedLimit.toInt()
        else -> settings.freeFeaturedLimit.toInt()
    }

    fun canCreateListing(
        activeOwnerPropertyCount: Int,
        planId: String,
        settings: MonetizationSettings
    ): Boolean {
        val limit = listingLimitForPlan(planId, settings)
        return activeOwnerPropertyCount < limit
    }

    fun sortProperties(
        properties: List<Property>,
        sortOption: SortOption,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): List<Property> {
        return when (sortOption) {
            SortOption.FEATURED_FIRST -> properties.sortedWith(
                compareByDescending<Property> { effectivePromotionRank(it, nowEpochMillis) }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
            SortOption.NEWEST -> properties.sortedByDescending { it.createdAt?.seconds ?: 0L }
            SortOption.PRICE_LOW_HIGH -> properties.sortedBy { it.price }
            SortOption.PRICE_HIGH_LOW -> properties.sortedByDescending { it.price }
            SortOption.MOST_VIEWED -> properties.sortedByDescending { it.viewsCount }
            SortOption.MOST_POPULAR -> properties.sortedByDescending {
                it.bookingsCount * 3 + it.favoritesCount * 2 + it.viewsCount
            }
        }
    }

    fun formatMoney(amount: Double, currency: String): String {
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            minimumFractionDigits = 0
        }
        return "$currency ${nf.format(amount)}"
    }

    fun newIdempotencyKey(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"
}
