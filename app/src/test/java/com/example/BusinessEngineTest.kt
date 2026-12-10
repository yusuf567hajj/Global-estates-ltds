package com.example

import com.example.core.BusinessEngine
import com.example.core.SortOption
import com.example.data.model.AvailabilityBlock
import com.example.data.model.MonetizationSettings
import com.example.data.model.Property
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class BusinessEngineTest {

    @Test
    fun promotionRanking_ranksTopAbovePremiumAboveFeaturedAboveNormal() {
        val now = 1_700_000_000_000L
        val future = Timestamp(Date(now + 86_400_000L))
        val normal = Property(id = "n", promotionStatus = "none", promotionPlan = "none")
        val featured = Property(id = "f", promotionStatus = "active", promotionPlan = "featured", promotionExpiresAt = future)
        val premium = Property(id = "p", promotionStatus = "active", promotionPlan = "premium", promotionExpiresAt = future)
        val top = Property(id = "t", promotionStatus = "active", promotionPlan = "top_placement", promotionExpiresAt = future)

        val sorted = BusinessEngine.sortProperties(
            listOf(normal, featured, premium, top),
            SortOption.FEATURED_FIRST,
            nowEpochMillis = now
        )
        assertEquals(listOf("t", "p", "f", "n"), sorted.map { it.id })
    }

    @Test
    fun promotionRanking_autoExpiresWhenTimestampInPast() {
        val now = 1_700_000_000_000L
        val expired = Property(
            id = "exp",
            promotionStatus = "active",
            promotionPlan = "top_placement",
            promotionExpiresAt = Timestamp(Date(now - 60_000L))
        )
        assertEquals(0, BusinessEngine.effectivePromotionRank(expired, now))
        assertNull(BusinessEngine.effectivePromotionLabel(expired, now))
    }

    @Test
    fun bookingBreakdown_calculatesTenPercentCommissionForVacationAndOutings() {
        val vacation = BusinessEngine.calculateBookingBreakdown(
            nightlyPrice = 20_000.0,
            nights = 3L,
            category = "Vacation",
            commissionPercent = 10.0
        )
        assertEquals(60_000.0, vacation.totalAmount, 0.01)
        assertEquals(6_000.0, vacation.commissionAmount, 0.01)
        assertEquals(54_000.0, vacation.hostPayout, 0.01)

        val rent = BusinessEngine.calculateBookingBreakdown(
            nightlyPrice = 50_000.0,
            nights = 1L,
            category = "Rent",
            commissionPercent = 10.0
        )
        assertEquals(0.0, rent.commissionAmount, 0.01)
        assertEquals(50_000.0, rent.hostPayout, 0.01)
    }

    @Test
    fun availabilityOverlap_rejectsOverlappingAndInvalidRanges() {
        val existing = listOf(
            AvailabilityBlock(startDateEpoch = 1000L, endDateEpoch = 2000L)
        )
        assertTrue(BusinessEngine.hasDateOverlap(1500L, 2500L, existing))
        assertTrue(BusinessEngine.hasDateOverlap(1000L, 1000L, existing))
        assertFalse(BusinessEngine.hasDateOverlap(2000L, 3000L, existing))
        assertFalse(BusinessEngine.hasDateOverlap(500L, 1000L, existing))
    }

    @Test
    fun subscriptionLimits_enforceFreeAndPaidTiers() {
        val settings = MonetizationSettings()
        assertTrue(BusinessEngine.canCreateListing(0, "free", settings))
        assertFalse(BusinessEngine.canCreateListing(1, "free", settings))
        assertTrue(BusinessEngine.canCreateListing(9, "basic", settings))
        assertFalse(BusinessEngine.canCreateListing(10, "basic", settings))
        assertEquals(50, BusinessEngine.listingLimitForPlan("pro", settings))
        assertEquals(200, BusinessEngine.listingLimitForPlan("agency", settings))
    }
}
