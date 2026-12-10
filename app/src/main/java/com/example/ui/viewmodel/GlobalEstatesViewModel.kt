package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.BusinessEngine
import com.example.core.SortOption
import com.example.core.friendlyErrorMessage
import com.example.data.model.AvailabilityBlock
import com.example.data.model.Booking
import com.example.data.model.Favorite
import com.example.data.model.Inquiry
import com.example.data.model.MonetizationSettings
import com.example.data.model.NotificationItem
import com.example.data.model.Payment
import com.example.data.model.Payout
import com.example.data.model.Property
import com.example.data.model.PromotionPlanInfo
import com.example.data.model.ReferralFee
import com.example.data.model.Review
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.AiListingRepository
import com.example.data.repository.CheckoutInitResult
import com.example.data.repository.DescriptionStyle
import com.example.data.repository.ListingFactsInput
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.PaymentRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchFilters(
    val query: String = "",
    val country: String = "All Countries",
    val category: String = "All",
    val propertyType: String = "All",
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val minBedrooms: Int = 0,
    val minBathrooms: Int = 0,
    val minGuests: Int = 0,
    val amenities: Set<String> = emptySet(),
    val promotedOnly: Boolean = false,
    val sortOption: SortOption = SortOption.FEATURED_FIRST,
    val gridView: Boolean = true,
    val pageSize: Int = 20,
    val currentPage: Int = 1
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class GlobalEstatesViewModel(
    private val marketplaceRepo: MarketplaceRepository,
    private val paymentRepo: PaymentRepository,
    private val aiRepo: AiListingRepository,
    val currentUserId: String,
    val currentUserEmail: String
) : ViewModel() {

    val isAdminUser: Boolean = currentUserEmail.equals("yusufmasoud522@gmail.com", ignoreCase = true)

    private val _filters = MutableStateFlow(SearchFilters())
    val filters: StateFlow<SearchFilters> = _filters.asStateFlow()

    private val _selectedPropertyId = MutableStateFlow<String?>(null)
    val selectedPropertyId: StateFlow<String?> = _selectedPropertyId.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _activeCheckout = MutableStateFlow<CheckoutInitResult?>(null)
    val activeCheckout: StateFlow<CheckoutInitResult?> = _activeCheckout.asStateFlow()

    private val _lastPaymentResult = MutableStateFlow<Payment?>(null)
    val lastPaymentResult: StateFlow<Payment?> = _lastPaymentResult.asStateFlow()

    private val _lastPaymentFailureReason = MutableStateFlow<String?>(null)
    val lastPaymentFailureReason: StateFlow<String?> = _lastPaymentFailureReason.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private fun <T> Flow<T>.asUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val rootError = fsErr ?: error
                Log.w(tag, "Stream error", rootError)
                emit(UiState.Error(friendlyErrorMessage(rootError)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val userProfile: StateFlow<UserProfile?> = marketplaceRepo.observeUserProfile(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val monetizationSettings: StateFlow<MonetizationSettings> = paymentRepo.observeMonetizationSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MonetizationSettings())

    val publishedPropertiesState: StateFlow<UiState<List<Property>>> =
        marketplaceRepo.observePublishedProperties().asUiState("PublishedProps")

    val filteredProperties: StateFlow<List<Property>> = combine(
        publishedPropertiesState,
        _filters
    ) { state, filter ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        val matched = list.filter { p ->
            val q = filter.query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                p.title.lowercase().contains(q) ||
                p.city.lowercase().contains(q) ||
                p.location.lowercase().contains(q) ||
                p.country.lowercase().contains(q) ||
                p.description.lowercase().contains(q)
            val matchesCountry = filter.country == "All Countries" ||
                p.country.equals(filter.country, ignoreCase = true)
            val matchesCategory = filter.category == "All" ||
                p.category.equals(filter.category, ignoreCase = true)
            val matchesType = filter.propertyType == "All" ||
                p.propertyType.equals(filter.propertyType, ignoreCase = true)
            val matchesMinPrice = filter.minPrice == null || p.price >= filter.minPrice
            val matchesMaxPrice = filter.maxPrice == null || p.price <= filter.maxPrice
            val matchesBeds = p.bedrooms >= filter.minBedrooms
            val matchesBaths = p.bathrooms >= filter.minBathrooms
            val matchesGuests = p.guests >= filter.minGuests || p.category in listOf("Land", "Buy Property")
            val matchesAmenities = filter.amenities.isEmpty() ||
                filter.amenities.all { req -> p.amenities.any { it.equals(req, ignoreCase = true) } }
            val matchesPromo = !filter.promotedOnly || BusinessEngine.effectivePromotionRank(p) > 0

            matchesQuery && matchesCountry && matchesCategory && matchesType &&
                matchesMinPrice && matchesMaxPrice && matchesBeds && matchesBaths &&
                matchesGuests && matchesAmenities && matchesPromo
        }
        BusinessEngine.sortProperties(matched, filter.sortOption)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val favorites: StateFlow<List<Favorite>> = marketplaceRepo.observeFavorites(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val guestBookings: StateFlow<List<Booking>> = marketplaceRepo.observeGuestBookings(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ownerProperties: StateFlow<List<Property>> = marketplaceRepo.observeOwnerProperties(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ownerBookings: StateFlow<List<Booking>> = marketplaceRepo.observeOwnerBookings(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ownerInquiries: StateFlow<List<Inquiry>> = marketplaceRepo.observeOwnerInquiries(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val senderInquiries: StateFlow<List<Inquiry>> = marketplaceRepo.observeSenderInquiries(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userPayments: StateFlow<List<Payment>> = paymentRepo.observeUserPayments(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ownerPayouts: StateFlow<List<Payout>> = paymentRepo.observeOwnerPayouts(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = marketplaceRepo.observeNotifications(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Selected property details streams
    val selectedPropertyAvailability: StateFlow<List<AvailabilityBlock>> = _selectedPropertyId
        .flatMapLatest { propId ->
            if (propId.isNullOrBlank()) flowOf(emptyList())
            else marketplaceRepo.observeAvailability(propId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedPropertyReviews: StateFlow<List<Review>> = _selectedPropertyId
        .flatMapLatest { propId ->
            if (propId.isNullOrBlank()) flowOf(emptyList())
            else marketplaceRepo.observeReviews(propId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin streams (active only when isAdminUser == true)
    val adminAllProperties: StateFlow<List<Property>> =
        (if (isAdminUser) marketplaceRepo.observeAllPropertiesAdmin() else flowOf(emptyList()))
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllUsers: StateFlow<List<UserProfile>> =
        (if (isAdminUser) marketplaceRepo.observeAllUsersAdmin() else flowOf(emptyList()))
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllPayments: StateFlow<List<Payment>> =
        (if (isAdminUser) paymentRepo.observeAllPaymentsAdmin() else flowOf(emptyList()))
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllBookings: StateFlow<List<Booking>> =
        (if (isAdminUser) marketplaceRepo.observeAllBookingsAdmin() else flowOf(emptyList()))
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val referralFees: StateFlow<List<ReferralFee>> =
        paymentRepo.observeReferralFees(isAdminUser, currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val profileResult = marketplaceRepo.ensureUserProfile()
            val name = profileResult.getOrNull()?.greetingName()
                ?: currentUserEmail.substringBefore("@").ifBlank { "Global Estates" }
            marketplaceRepo.seedSampleListingsIfEmpty(name)
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun showMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun updateFilters(transform: (SearchFilters) -> SearchFilters) {
        _filters.update { transform(it) }
    }

    fun selectPropertyForDetail(propertyId: String) {
        _selectedPropertyId.value = propertyId
        viewModelScope.launch {
            marketplaceRepo.recordUniquePropertyView(propertyId)
        }
    }

    fun promotionPlansFromSettings(settings: MonetizationSettings): List<PromotionPlanInfo> = listOf(
        PromotionPlanInfo(
            id = "featured",
            name = "Featured",
            price = settings.featuredPrice,
            days = settings.featuredDays,
            active = settings.featuredActive,
            currency = settings.currency,
            benefits = listOf("Highlighted Featured badge", "Boosted above normal listings", "${settings.featuredDays} days active placement")
        ),
        PromotionPlanInfo(
            id = "premium",
            name = "Premium",
            price = settings.premiumPrice,
            days = settings.premiumDays,
            active = settings.premiumActive,
            currency = settings.currency,
            benefits = listOf("Gold Premium badge", "Ranked above Featured & Normal listings", "${settings.premiumDays} days priority visibility")
        ),
        PromotionPlanInfo(
            id = "top_placement",
            name = "Top Placement",
            price = settings.topPlacementPrice,
            days = settings.topPlacementDays,
            active = settings.topPlacementActive,
            currency = settings.currency,
            benefits = listOf("#1 Top Placement tier", "Pinned at top of marketplace search", "${settings.topPlacementDays} days maximum exposure")
        )
    )

    fun toggleFavorite(property: Property) {
        val isFav = favorites.value.any { it.propertyId == property.id }
        viewModelScope.launch {
            marketplaceRepo.toggleFavorite(property, isFav)
                .onSuccess { saved ->
                    _actionMessage.value = if (saved) "Saved to your properties." else "Removed from saved."
                }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
        }
    }

    fun updateProfilePreferences(
        displayName: String,
        phone: String?,
        role: String,
        country: String,
        language: String,
        currency: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            marketplaceRepo.updateUserProfilePreferences(
                userId = currentUserId,
                displayName = displayName,
                phone = phone,
                role = role,
                country = country,
                preferredLanguage = language,
                preferredCurrency = currency
            ).onSuccess {
                _actionMessage.value = "Profile & preferences updated."
            }.onFailure {
                _actionMessage.value = friendlyErrorMessage(it)
            }
            _isBusy.value = false
        }
    }

    fun publishOrUpdateProperty(
        property: Property,
        isEdit: Boolean,
        onSuccess: (String) -> Unit,
        onUpgradeRequired: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = userProfile.value ?: marketplaceRepo.ensureUserProfile().getOrNull()
            if (profile == null) {
                _actionMessage.value = "Unable to verify account profile."
                _isBusy.value = false
                return@launch
            }
            if (isEdit) {
                marketplaceRepo.updateProperty(property)
                    .onSuccess {
                        _actionMessage.value = "Listing updated."
                        onSuccess(property.id)
                    }
                    .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
            } else {
                val enriched = property.copy(
                    hostName = profile.greetingName(),
                    hostRole = profile.role.ifBlank { "owner" }
                )
                marketplaceRepo.createPropertyWithPlanEnforcement(enriched, profile, monetizationSettings.value)
                    .onSuccess { newId ->
                        _actionMessage.value = "Listing published to Global Estates!"
                        onSuccess(newId)
                    }
                    .onFailure { err ->
                        val msg = friendlyErrorMessage(err)
                        if (msg.contains("Upgrade your plan", ignoreCase = true)) {
                            onUpgradeRequired(msg)
                        } else {
                            _actionMessage.value = msg
                        }
                    }
            }
            _isBusy.value = false
        }
    }

    fun softDeleteProperty(propertyId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            marketplaceRepo.softDeleteProperty(propertyId)
                .onSuccess { _actionMessage.value = "Listing removed from marketplace." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
            _isBusy.value = false
        }
    }

    fun blockDates(property: Property, startEpochSec: Long, endEpochSec: Long, note: String) {
        viewModelScope.launch {
            _isBusy.value = true
            marketplaceRepo.blockOwnerDates(property, startEpochSec, endEpochSec, note)
                .onSuccess { _actionMessage.value = "Dates blocked on availability calendar." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
            _isBusy.value = false
        }
    }

    fun unblockDates(propertyId: String, blockId: String) {
        viewModelScope.launch {
            marketplaceRepo.unblockDates(propertyId, blockId)
                .onSuccess { _actionMessage.value = "Availability block removed." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
        }
    }

    fun createBookingAndStartCheckout(
        property: Property,
        checkInEpochSec: Long,
        checkOutEpochSec: Long,
        guestsCount: Long,
        onCheckoutReady: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = userProfile.value ?: marketplaceRepo.ensureUserProfile().getOrNull()
            if (profile == null) {
                _actionMessage.value = "Please sign in again to book."
                _isBusy.value = false
                return@launch
            }
            val bookingResult = marketplaceRepo.createBooking(
                property = property,
                guestProfile = profile,
                checkInEpochSec = checkInEpochSec,
                checkOutEpochSec = checkOutEpochSec,
                guestsCount = guestsCount,
                settings = monetizationSettings.value
            )
            bookingResult.onSuccess { booking ->
                val checkoutRes = paymentRepo.initiateCheckout(
                    paymentType = "booking",
                    amount = booking.totalAmount,
                    currency = booking.currency,
                    platformFee = booking.commissionAmount,
                    hostPayout = booking.hostPayout,
                    ownerId = booking.ownerId,
                    propertyId = booking.propertyId,
                    propertyTitle = booking.propertyTitle,
                    bookingId = booking.id,
                    demoPayment = booking.demoBooking
                )
                checkoutRes.onSuccess { checkout ->
                    _activeCheckout.value = checkout
                    onCheckoutReady()
                }.onFailure { _actionMessage.value = friendlyErrorMessage(it) }
            }.onFailure {
                _actionMessage.value = friendlyErrorMessage(it)
            }
            _isBusy.value = false
        }
    }

    fun startBookingCheckoutForExisting(
        booking: Booking,
        onCheckoutReady: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            paymentRepo.initiateCheckout(
                paymentType = "booking",
                amount = booking.totalAmount,
                currency = booking.currency,
                platformFee = booking.commissionAmount,
                hostPayout = booking.hostPayout,
                ownerId = booking.ownerId,
                propertyId = booking.propertyId,
                propertyTitle = booking.propertyTitle,
                bookingId = booking.id,
                demoPayment = booking.demoBooking
            ).onSuccess { checkout ->
                _activeCheckout.value = checkout
                onCheckoutReady()
            }.onFailure {
                _actionMessage.value = friendlyErrorMessage(it)
            }
            _isBusy.value = false
        }
    }

    fun startPromotionCheckout(
        property: Property,
        plan: PromotionPlanInfo,
        onCheckoutReady: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            paymentRepo.initiateCheckout(
                paymentType = "listing_promotion",
                amount = plan.price,
                currency = plan.currency,
                platformFee = plan.price,
                hostPayout = 0.0,
                ownerId = property.ownerId,
                propertyId = property.id,
                propertyTitle = property.title,
                planId = plan.id,
                demoPayment = property.demoListing
            ).onSuccess { checkout ->
                _activeCheckout.value = checkout
                onCheckoutReady()
            }.onFailure {
                _actionMessage.value = friendlyErrorMessage(it)
            }
            _isBusy.value = false
        }
    }

    fun startSubscriptionCheckout(
        planId: String,
        price: Double,
        currency: String,
        onCheckoutReady: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            paymentRepo.initiateCheckout(
                paymentType = "subscription",
                amount = price,
                currency = currency,
                platformFee = price,
                hostPayout = 0.0,
                ownerId = currentUserId,
                planId = planId
            ).onSuccess { checkout ->
                _activeCheckout.value = checkout
                onCheckoutReady()
            }.onFailure {
                _actionMessage.value = friendlyErrorMessage(it)
            }
            _isBusy.value = false
        }
    }

    fun completeSandboxPayment(onSuccess: () -> Unit, onFailure: () -> Unit) {
        val checkout = _activeCheckout.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            paymentRepo.confirmSandboxCheckoutPayment(checkout.paymentId, monetizationSettings.value)
                .onSuccess { payment ->
                    _lastPaymentResult.value = payment
                    _lastPaymentFailureReason.value = null
                    _isBusy.value = false
                    onSuccess()
                }
                .onFailure { err ->
                    _lastPaymentFailureReason.value = friendlyErrorMessage(err)
                    _isBusy.value = false
                    onFailure()
                }
        }
    }

    fun cancelActivePayment(failed: Boolean = false, reason: String = "Payment cancelled by user", onDone: () -> Unit) {
        val checkout = _activeCheckout.value
        viewModelScope.launch {
            if (checkout != null) {
                paymentRepo.markPaymentCancelledOrFailed(checkout.paymentId, failed)
            }
            _lastPaymentFailureReason.value = reason
            onDone()
        }
    }

    fun updateBookingStatus(booking: Booking, status: String) {
        viewModelScope.launch {
            marketplaceRepo.ownerUpdateBookingStatus(booking, status)
                .onSuccess { _actionMessage.value = "Booking marked as $status." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
        }
    }

    fun submitInquiry(
        property: Property,
        name: String,
        email: String,
        phone: String,
        message: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            marketplaceRepo.submitInquiry(property, name, email, phone, message)
                .onSuccess {
                    _actionMessage.value = "Enquiry sent to ${property.hostName}."
                    onSuccess()
                }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
            _isBusy.value = false
        }
    }

    fun updateInquiry(inquiryId: String, inboxStatus: String? = null, leadStatus: String? = null, reply: String? = null) {
        viewModelScope.launch {
            marketplaceRepo.updateInquiryStatus(inquiryId, inboxStatus, leadStatus, reply)
                .onSuccess { _actionMessage.value = "Enquiry updated." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
        }
    }

    fun submitReview(property: Property, booking: Booking, rating: Long, comment: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val reviewerName = userProfile.value?.greetingName()
                ?: currentUserEmail.substringBefore("@").ifBlank { "Guest" }
            marketplaceRepo.submitVerifiedReview(property, booking, reviewerName, rating, comment)
                .onSuccess {
                    _actionMessage.value = "Thank you! Your verified review has been published."
                    onSuccess()
                }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
            _isBusy.value = false
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            marketplaceRepo.markNotificationRead(currentUserId, notificationId)
        }
    }

    // AI Listing Assistant
    fun generateAiDescription(facts: ListingFactsInput, style: DescriptionStyle, onResult: (String) -> Unit) {
        runAiFlow({ aiRepo.generateDescriptionStream(facts, style) }, onResult)
    }

    fun improveAiDescription(facts: ListingFactsInput, onResult: (String) -> Unit) {
        runAiFlow({ aiRepo.improveDescriptionStream(facts) }, onResult)
    }

    fun translateAiDescription(text: String, language: String, onResult: (String) -> Unit) {
        runAiFlow({ aiRepo.translateDescriptionStream(text, language) }, onResult)
    }

    private fun runAiFlow(streamProvider: () -> Flow<String>, onResult: (String) -> Unit) {
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                var finalOutput = ""
                streamProvider().collect { text ->
                    finalOutput = text
                }
                _aiState.value = AiUiState.Success(finalOutput)
                onResult(finalOutput)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GlobalEstatesVM", "AI generation error", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "AI generation failed.")
            }
        }
    }

    fun resetAiState() {
        _aiState.value = AiUiState.Idle
    }

    // Admin actions
    fun adminSaveMonetizationSettings(settings: MonetizationSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            paymentRepo.saveMonetizationSettings(settings)
                .onSuccess { _actionMessage.value = "Platform pricing & commission saved." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
            _isBusy.value = false
        }
    }

    fun adminUpdateProperty(propertyId: String, status: String? = null, promoPlan: String? = null, promoStatus: String? = null, promoDays: Long? = null) {
        viewModelScope.launch {
            marketplaceRepo.adminUpdatePropertyStatusOrPromotion(propertyId, status, promoPlan, promoStatus, promoDays)
                .onSuccess { _actionMessage.value = "Property updated by Admin." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
        }
    }

    fun adminChangeUserRole(targetUserId: String, newRole: String) {
        viewModelScope.launch {
            marketplaceRepo.adminUpdateUserRole(targetUserId, newRole)
                .onSuccess { _actionMessage.value = "User role updated to $newRole." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
        }
    }

    fun adminRefundPayment(payment: Payment, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            paymentRepo.adminRefundPayment(payment, reason)
                .onSuccess { _actionMessage.value = "Refund recorded cleanly." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
            _isBusy.value = false
        }
    }

    fun adminSaveReferralFee(referral: ReferralFee) {
        viewModelScope.launch {
            _isBusy.value = true
            paymentRepo.createOrUpdateReferralFee(referral)
                .onSuccess { _actionMessage.value = "Referral fee ledger updated." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
            _isBusy.value = false
        }
    }

    fun adminModerateReview(propertyId: String, reviewId: String, status: String) {
        viewModelScope.launch {
            marketplaceRepo.adminModerateReview(propertyId, reviewId, status)
                .onSuccess { _actionMessage.value = "Review moderation updated." }
                .onFailure { _actionMessage.value = friendlyErrorMessage(it) }
        }
    }
}
