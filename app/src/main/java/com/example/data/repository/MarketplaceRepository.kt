package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.BusinessEngine
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AvailabilityBlock
import com.example.data.model.Booking
import com.example.data.model.Favorite
import com.example.data.model.Inquiry
import com.example.data.model.MonetizationSettings
import com.example.data.model.NotificationItem
import com.example.data.model.Property
import com.example.data.model.Review
import com.example.data.model.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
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
import java.util.Date

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    constructor(context: Context, auth: FirebaseAuth) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = auth
    )

    private val viewedPropertyIds = mutableSetOf<String>()

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google to continue.")

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val firebaseUser = auth.currentUser!!
            val profile = UserProfile(
                userId = uid,
                displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: firebaseUser.email?.substringBefore("@").orEmpty().ifBlank { "Member" },
                email = firebaseUser.email.orEmpty(),
                photoUrl = firebaseUser.photoUrl?.toString(),
                role = "customer",
                country = "Kenya",
                subscriptionPlanId = "free",
                subscriptionStatus = "active",
                preferredLanguage = "English",
                preferredCurrency = "KSh"
            )
            docRef.set(profile.toCreateMap()).await()
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateUserProfilePreferences(
        userId: String,
        displayName: String,
        phone: String?,
        role: String,
        country: String,
        preferredLanguage: String,
        preferredCurrency: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Unauthorized profile update" }
            val safeRole = if (role in listOf("customer", "owner", "agent")) role else "customer"
            val payload = mapOf(
                "displayName" to displayName.trim().ifBlank { "Member" },
                "phone" to phone?.trim()?.takeIf { it.isNotBlank() },
                "role" to safeRole,
                "country" to country,
                "preferredLanguage" to preferredLanguage,
                "preferredCurrency" to preferredCurrency,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(userId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePublishedProperties(): Flow<List<Property>> = flow {
        val path = "properties"
        emitAll(
            db.collection("properties")
                .whereEqualTo("status", "published")
                .snapshots()
                .map { snap -> snap.toObjects(Property::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOwnerProperties(ownerId: String): Flow<List<Property>> = flow {
        val path = "properties"
        emitAll(
            db.collection("properties")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Property::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status != "deleted" }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == ownerId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllPropertiesAdmin(): Flow<List<Property>> = flow {
        val path = "properties"
        emitAll(
            db.collection("properties")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Property::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createPropertyWithPlanEnforcement(
        property: Property,
        userProfile: UserProfile,
        settings: MonetizationSettings
    ): Result<String> {
        var path = "properties"
        return try {
            val uid = requireUserId()
            // Authoritative listing plan enforcement from live Firestore count
            val existingOwned = db.collection("properties")
                .whereEqualTo("ownerId", uid)
                .get()
                .await()
                .toObjects(Property::class.java)
                .count { it.status == "published" || it.status == "draft" || it.status == "pending" }

            val limit = BusinessEngine.listingLimitForPlan(userProfile.subscriptionPlanId, settings)
            if (existingOwned >= limit) {
                return Result.failure(
                    IllegalStateException(
                        "Upgrade your plan to add more listings (current ${userProfile.subscriptionPlanId.replaceFirstChar { it.uppercase() }} limit: $limit)."
                    )
                )
            }

            val docRef = db.collection("properties").document()
            path = docRef.path
            docRef.set(property.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProperty(property: Property): Result<Unit> {
        val path = "properties/${property.id}"
        return try {
            requireUserId()
            require(property.id.isNotBlank()) { "Missing property ID." }
            val payload = mapOf(
                "title" to property.title.trim(),
                "description" to property.description.trim(),
                "propertyType" to property.propertyType,
                "category" to property.category,
                "country" to property.country,
                "city" to property.city.trim(),
                "location" to property.location.trim(),
                "address" to property.address?.trim()?.takeIf { it.isNotBlank() },
                "bedrooms" to property.bedrooms,
                "bathrooms" to property.bathrooms,
                "guests" to property.guests,
                "size" to property.size,
                "sizeUnit" to property.sizeUnit,
                "price" to property.price,
                "currency" to property.currency,
                "amenities" to property.amenities.take(25),
                "imageUrls" to property.imageUrls.take(12),
                "coverImageUrl" to (property.coverImageUrl.ifBlank { property.imageUrls.firstOrNull().orEmpty() }),
                "status" to property.status,
                "latitude" to property.latitude,
                "longitude" to property.longitude,
                "landTenure" to property.landTenure?.trim()?.takeIf { it.isNotBlank() },
                "landTitleRef" to property.landTitleRef?.trim()?.takeIf { it.isNotBlank() },
                "landRoadAccess" to property.landRoadAccess?.trim()?.takeIf { it.isNotBlank() },
                "landUtilities" to property.landUtilities?.trim()?.takeIf { it.isNotBlank() },
                "landBoundaryGeoJson" to property.landBoundaryGeoJson?.trim()?.takeIf { it.isNotBlank() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("properties").document(property.id).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun softDeleteProperty(propertyId: String): Result<Unit> {
        val path = "properties/$propertyId"
        return try {
            requireUserId()
            db.collection("properties").document(propertyId).update(
                mapOf(
                    "status" to "deleted",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePropertyStatusOrPromotion(
        propertyId: String,
        status: String? = null,
        promotionPlan: String? = null,
        promotionStatus: String? = null,
        promotionDays: Long? = null
    ): Result<Unit> {
        val path = "properties/$propertyId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            status?.let { updates["status"] = it }
            promotionPlan?.let { updates["promotionPlan"] = it }
            promotionStatus?.let { updates["promotionStatus"] = it }
            if (promotionDays != null && promotionStatus == "active") {
                updates["promotionExpiresAt"] = Timestamp(Date(System.currentTimeMillis() + promotionDays * 86_400_000L))
            }
            db.collection("properties").document(propertyId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserRole(targetUserId: String, newRole: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "role" to newRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordUniquePropertyView(propertyId: String) {
        if (propertyId.isBlank() || !viewedPropertyIds.add(propertyId)) return
        val path = "properties/$propertyId"
        try {
            if (auth.currentUser == null) return
            db.collection("properties").document(propertyId).update(
                mapOf(
                    "viewsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    // Availability calendar
    fun observeAvailability(propertyId: String): Flow<List<AvailabilityBlock>> = flow {
        val path = "properties/$propertyId/availability"
        emitAll(
            db.collection("properties").document(propertyId)
                .collection("availability")
                .snapshots()
                .map { snap -> snap.toObjects(AvailabilityBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun blockOwnerDates(
        property: Property,
        startEpochSec: Long,
        endEpochSec: Long,
        note: String
    ): Result<Unit> {
        var path = "properties/${property.id}/availability"
        return try {
            val uid = requireUserId()
            val ref = db.collection("properties").document(property.id)
                .collection("availability").document()
            path = ref.path
            val block = AvailabilityBlock(
                propertyId = property.id,
                ownerId = property.ownerId,
                createdBy = uid,
                startDateEpoch = startEpochSec,
                endDateEpoch = endEpochSec,
                reason = "owner_blocked",
                note = note.ifBlank { "Owner blocked" }
            )
            ref.set(block.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockDates(propertyId: String, blockId: String): Result<Unit> {
        val path = "properties/$propertyId/availability/$blockId"
        return try {
            requireUserId()
            db.collection("properties").document(propertyId)
                .collection("availability").document(blockId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Favorites
    fun observeFavorites(userId: String): Flow<List<Favorite>> = flow {
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snap -> snap.toObjects(Favorite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleFavorite(property: Property, currentlyFavorited: Boolean): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/favorites/${property.id}"
        return try {
            val favRef = db.collection("users").document(uid).collection("favorites").document(property.id)
            if (currentlyFavorited) {
                favRef.delete().await()
                if (property.favoritesCount > 0L) {
                    db.collection("properties").document(property.id).update(
                        mapOf(
                            "favoritesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(false)
            } else {
                val fav = Favorite(
                    userId = uid,
                    propertyId = property.id,
                    propertyTitle = property.title,
                    propertyCity = property.city,
                    propertyCountry = property.country,
                    propertyCategory = property.category,
                    propertyPrice = property.price,
                    propertyCurrency = property.currency,
                    coverImage = property.coverImageUrl
                )
                favRef.set(fav.toCreateMap()).await()
                db.collection("properties").document(property.id).update(
                    mapOf(
                        "favoritesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Bookings
    fun observeGuestBookings(guestId: String): Flow<List<Booking>> = flow {
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("guestId", guestId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == guestId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOwnerBookings(ownerId: String): Flow<List<Booking>> = flow {
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == ownerId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllBookingsAdmin(): Flow<List<Booking>> = flow {
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createBooking(
        property: Property,
        guestProfile: UserProfile,
        checkInEpochSec: Long,
        checkOutEpochSec: Long,
        guestsCount: Long,
        settings: MonetizationSettings
    ): Result<Booking> {
        var path = "bookings"
        return try {
            val uid = requireUserId()
            if (property.status != "published") {
                return Result.failure(IllegalStateException("This property is currently unavailable for booking."))
            }
            if (guestsCount < 1 || guestsCount > property.guests.coerceAtLeast(1)) {
                return Result.failure(IllegalStateException("Guest count exceeds the limit of ${property.guests}."))
            }
            val existingBlocks = db.collection("properties").document(property.id)
                .collection("availability").get().await()
                .toObjects(AvailabilityBlock::class.java)
            if (BusinessEngine.hasDateOverlap(checkInEpochSec, checkOutEpochSec, existingBlocks)) {
                return Result.failure(IllegalStateException("Selected dates overlap with an existing booking or blocked range."))
            }

            val nights = ((checkOutEpochSec - checkInEpochSec) / 86_400L).coerceAtLeast(1L)
            val breakdown = BusinessEngine.calculateBookingBreakdown(
                nightlyPrice = property.price,
                nights = nights,
                category = property.category,
                commissionPercent = settings.commissionPercent
            )

            val bookingRef = db.collection("bookings").document()
            path = bookingRef.path
            val booking = Booking(
                id = bookingRef.id,
                propertyId = property.id,
                propertyTitle = property.title,
                propertyCategory = property.category,
                propertyCoverImage = property.coverImageUrl,
                guestId = uid,
                guestName = guestProfile.greetingName(),
                guestEmail = guestProfile.email,
                ownerId = property.ownerId,
                hostName = property.hostName,
                checkInEpoch = checkInEpochSec,
                checkOutEpoch = checkOutEpochSec,
                nights = nights,
                guestsCount = guestsCount,
                nightlyPrice = property.price,
                serviceFee = breakdown.serviceFee,
                totalAmount = breakdown.totalAmount,
                currency = property.currency,
                commissionRate = breakdown.commissionPercent,
                commissionAmount = breakdown.commissionAmount,
                hostPayout = breakdown.hostPayout,
                status = "pending",
                paymentStatus = "pending",
                demoBooking = property.demoListing
            )
            val blockRef = db.collection("properties").document(property.id)
                .collection("availability").document("blk_${bookingRef.id}")
            val block = AvailabilityBlock(
                propertyId = property.id,
                ownerId = property.ownerId,
                createdBy = uid,
                startDateEpoch = checkInEpochSec,
                endDateEpoch = checkOutEpochSec,
                reason = "booked",
                bookingId = bookingRef.id,
                note = "Reserved stay"
            )

            val batch = db.batch()
            batch.set(bookingRef, booking.toCreateMap())
            batch.set(blockRef, block.toCreateMap())
            batch.update(
                db.collection("properties").document(property.id),
                mapOf(
                    "bookingsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            // Notify owner
            val notifRef = db.collection("users").document(property.ownerId).collection("notifications").document()
            notifRef.set(
                NotificationItem(
                    userId = property.ownerId,
                    actorId = uid,
                    type = "booking_request",
                    title = "New Booking Request",
                    body = "${guestProfile.greetingName()} requested $nights night(s) at ${property.title}.",
                    targetId = bookingRef.id
                ).toCreateMap()
            ).await()

            Result.success(booking)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun ownerUpdateBookingStatus(booking: Booking, newStatus: String): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val notifRef = db.collection("users").document(booking.guestId).collection("notifications").document()
            notifRef.set(
                NotificationItem(
                    userId = booking.guestId,
                    actorId = uid,
                    type = "booking_confirmed",
                    title = "Booking ${newStatus.replaceFirstChar { it.uppercase() }}",
                    body = "Your booking for ${booking.propertyTitle} is now $newStatus.",
                    targetId = booking.id
                ).toCreateMap()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Reviews
    fun observeReviews(propertyId: String): Flow<List<Review>> = flow {
        val path = "properties/$propertyId/reviews"
        emitAll(
            db.collection("properties").document(propertyId).collection("reviews")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.moderationStatus != "removed" }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun submitVerifiedReview(
        property: Property,
        booking: Booking,
        reviewerName: String,
        rating: Long,
        comment: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val reviewId = "${booking.id}_$uid"
        val path = "properties/${property.id}/reviews/$reviewId"
        return try {
            val reviewRef = db.collection("properties").document(property.id)
                .collection("reviews").document(reviewId)
            val existing = reviewRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("You have already reviewed this stay."))
            }
            val review = Review(
                propertyId = property.id,
                bookingId = booking.id,
                reviewerId = uid,
                reviewerName = reviewerName,
                ownerId = property.ownerId,
                rating = rating.coerceIn(1L, 5L),
                comment = comment.trim()
            )
            reviewRef.set(review.toCreateMap()).await()

            val allReviews = db.collection("properties").document(property.id)
                .collection("reviews").get().await()
                .toObjects(Review::class.java)
                .filter { it.moderationStatus == "approved" }
            val avg = if (allReviews.isEmpty()) rating.toDouble() else allReviews.map { it.rating }.average()
            db.collection("properties").document(property.id).update(
                mapOf(
                    "ratingAvg" to avg,
                    "reviewCount" to allReviews.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Notify owner
            val notifRef = db.collection("users").document(property.ownerId).collection("notifications").document()
            notifRef.set(
                NotificationItem(
                    userId = property.ownerId,
                    actorId = uid,
                    type = "new_review",
                    title = "New ${rating}★ Review",
                    body = "$reviewerName reviewed ${property.title}.",
                    targetId = property.id
                ).toCreateMap()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminModerateReview(propertyId: String, reviewId: String, newStatus: String): Result<Unit> {
        val path = "properties/$propertyId/reviews/$reviewId"
        return try {
            requireUserId()
            db.collection("properties").document(propertyId).collection("reviews")
                .document(reviewId).update(
                    mapOf(
                        "moderationStatus" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Inquiries & Leads
    fun observeOwnerInquiries(ownerId: String): Flow<List<Inquiry>> = flow {
        val path = "inquiries"
        emitAll(
            db.collection("inquiries")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Inquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == ownerId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSenderInquiries(senderId: String): Flow<List<Inquiry>> = flow {
        val path = "inquiries"
        emitAll(
            db.collection("inquiries")
                .whereEqualTo("senderId", senderId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Inquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == senderId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitInquiry(
        property: Property,
        senderName: String,
        senderEmail: String,
        senderPhone: String,
        message: String
    ): Result<Unit> {
        var path = "inquiries"
        return try {
            val uid = requireUserId()
            val ref = db.collection("inquiries").document()
            path = ref.path
            val source = when (property.category) {
                "Land" -> "land_enquiry"
                "Buy Property" -> "purchase_enquiry"
                else -> "property_detail"
            }
            val inquiry = Inquiry(
                propertyId = property.id,
                propertyTitle = property.title,
                propertyCategory = property.category,
                ownerId = property.ownerId,
                senderId = uid,
                senderName = senderName,
                senderEmail = senderEmail,
                senderPhone = senderPhone,
                message = message,
                source = source
            )
            ref.set(inquiry.toCreateMap()).await()
            db.collection("properties").document(property.id).update(
                mapOf(
                    "enquiriesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val notifRef = db.collection("users").document(property.ownerId).collection("notifications").document()
            notifRef.set(
                NotificationItem(
                    userId = property.ownerId,
                    actorId = uid,
                    type = "new_enquiry",
                    title = "New Enquiry on ${property.title}",
                    body = message.take(90),
                    targetId = ref.id
                ).toCreateMap()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInquiryStatus(
        inquiryId: String,
        inboxStatus: String? = null,
        leadStatus: String? = null,
        ownerReply: String? = null
    ): Result<Unit> {
        val path = "inquiries/$inquiryId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            inboxStatus?.let { updates["inboxStatus"] = it }
            leadStatus?.let { updates["leadStatus"] = it }
            ownerReply?.let { updates["ownerReply"] = it.trim() }
            db.collection("inquiries").document(inquiryId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Notifications
    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("users").document(userId).collection("notifications")
                .document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Seeds realistic sample showcase properties (tagged demoListing = true) when the marketplace
     * is empty on first launch so visitors can immediately explore Nairobi, Diani, Mombasa, and
     * international listings.
     */
    suspend fun seedSampleListingsIfEmpty(hostName: String): Result<Int> {
        return try {
            val uid = requireUserId()
            val existing = db.collection("properties")
                .whereEqualTo("status", "published")
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) return Result.success(0)

            val samples = listOf(
                Property(
                    ownerId = uid,
                    hostName = hostName,
                    hostRole = "agent",
                    title = "Emerald Ridge Sky Penthouse",
                    description = "Architectural penthouse overlooking the Nairobi skyline and Karura canopy. Features floor-to-ceiling glass, private terrace, concierge reception, and solar backup.",
                    propertyType = "Apartment",
                    category = "Rent",
                    country = "Kenya",
                    city = "Nairobi",
                    location = "Westlands, Nairobi",
                    bedrooms = 3L,
                    bathrooms = 3L,
                    guests = 6L,
                    size = 245.0,
                    sizeUnit = "sqm",
                    price = 280000.0,
                    currency = "KSh",
                    amenities = listOf("WiFi", "Parking", "Security", "Gym", "Balcony", "Generator"),
                    imageUrls = listOf("res://img_nairobi_penthouse", "res://img_hero_estate"),
                    coverImageUrl = "res://img_nairobi_penthouse",
                    status = "published",
                    latitude = -1.2647,
                    longitude = 36.8019,
                    demoListing = true
                ),
                Property(
                    ownerId = uid,
                    hostName = hostName,
                    hostRole = "owner",
                    title = "Diani Coral Arch Beachfront Villa",
                    description = "Private Swahili-arch oceanfront sanctuary on Diani white sands with an infinity pool overlooking the Indian Ocean, shaded veranda, and full kitchen.",
                    propertyType = "Villa",
                    category = "Vacation",
                    country = "Kenya",
                    city = "Diani",
                    location = "Diani Beach, Kwale",
                    bedrooms = 4L,
                    bathrooms = 4L,
                    guests = 8L,
                    size = 410.0,
                    sizeUnit = "sqm",
                    price = 38500.0,
                    currency = "KSh",
                    amenities = listOf("WiFi", "Swimming pool", "Ocean view", "Air conditioning", "Kitchen", "Security"),
                    imageUrls = listOf("res://img_diani_villa", "res://img_hero_estate"),
                    coverImageUrl = "res://img_diani_villa",
                    status = "published",
                    latitude = -4.2798,
                    longitude = 39.5947,
                    demoListing = true
                ),
                Property(
                    ownerId = uid,
                    hostName = hostName,
                    hostRole = "owner",
                    title = "Cliffside Twilight Ocean Retreat",
                    description = "Curated architectural glass-and-timber coastal escape with heated infinity plunge pool, private sunset deck, and guided coastal excursion hosting.",
                    propertyType = "Villa",
                    category = "Outings",
                    country = "Kenya",
                    city = "Mombasa",
                    location = "Nyali Cliffside, Mombasa",
                    bedrooms = 3L,
                    bathrooms = 3L,
                    guests = 6L,
                    size = 320.0,
                    sizeUnit = "sqm",
                    price = 24000.0,
                    currency = "KSh",
                    amenities = listOf("Swimming pool", "Ocean view", "Parking", "Air conditioning", "WiFi", "Garden"),
                    imageUrls = listOf("res://img_hero_estate", "res://img_diani_villa"),
                    coverImageUrl = "res://img_hero_estate",
                    status = "published",
                    latitude = -4.0435,
                    longitude = 39.7145,
                    demoListing = true
                ),
                Property(
                    ownerId = uid,
                    hostName = hostName,
                    hostRole = "agent",
                    title = "Tigoni Emerald Ridge 5-Acre Parcel",
                    description = "Gently sloping fertile highland parcel surrounded by mature indigenous trees and panoramic ridge views. Ideal for a private estate or boutique eco-lodge.",
                    propertyType = "Land",
                    category = "Land",
                    country = "Kenya",
                    city = "Limuru",
                    location = "Tigoni Ridge, Kiambu",
                    bedrooms = 0L,
                    bathrooms = 0L,
                    guests = 0L,
                    size = 5.0,
                    sizeUnit = "acres",
                    price = 45000000.0,
                    currency = "KSh",
                    amenities = listOf("Borehole", "Security", "Perimeter wall", "Solar power"),
                    imageUrls = listOf("res://img_highland_land"),
                    coverImageUrl = "res://img_highland_land",
                    status = "published",
                    latitude = -1.1333,
                    longitude = 36.6667,
                    landTenure = "Freehold Title",
                    landTitleRef = "KIAMBU/TIGONI/DEMO-041",
                    landRoadAccess = "Tarmac frontage (150m private drive)",
                    landUtilities = "Three-phase power & borehole line at boundary",
                    landBoundaryGeoJson = "[[-1.1325,36.6655],[-1.1325,36.6678],[-1.1342,36.6678],[-1.1342,36.6655]]",
                    demoListing = true
                ),
                Property(
                    ownerId = uid,
                    hostName = hostName,
                    hostRole = "agent",
                    title = "Mayfair Heritage Residence",
                    description = "Refined Georgian townhouse residence in central London featuring bespoke marble finishes, private courtyard garden, and concierge security.",
                    propertyType = "House",
                    category = "Buy Property",
                    country = "United Kingdom",
                    city = "London",
                    location = "Mayfair, London",
                    bedrooms = 4L,
                    bathrooms = 4L,
                    guests = 8L,
                    size = 310.0,
                    sizeUnit = "sqm",
                    price = 4250000.0,
                    currency = "GBP",
                    amenities = listOf("WiFi", "Garden", "Security", "Concierge", "Furnished"),
                    imageUrls = listOf("res://img_nairobi_penthouse"),
                    coverImageUrl = "res://img_nairobi_penthouse",
                    status = "published",
                    latitude = 51.5095,
                    longitude = -0.1476,
                    demoListing = true
                ),
                Property(
                    ownerId = uid,
                    hostName = hostName,
                    hostRole = "agent",
                    title = "Palm Jumeirah Signature Marina Villa",
                    description = "Waterfront luxury villa on Palm Jumeirah offering private pool deck, climate-controlled interiors, and panoramic marina views.",
                    propertyType = "Villa",
                    category = "Buy Property",
                    country = "UAE",
                    city = "Dubai",
                    location = "Palm Jumeirah, Dubai",
                    bedrooms = 5L,
                    bathrooms = 6L,
                    guests = 10L,
                    size = 580.0,
                    sizeUnit = "sqm",
                    price = 3900000.0,
                    currency = "USD",
                    amenities = listOf("Swimming pool", "Ocean view", "Air conditioning", "Parking", "Gym", "Security"),
                    imageUrls = listOf("res://img_diani_villa", "res://img_hero_estate"),
                    coverImageUrl = "res://img_diani_villa",
                    status = "published",
                    latitude = 25.1124,
                    longitude = 55.1390,
                    demoListing = true
                )
            )

            val batch = db.batch()
            samples.forEach { sample ->
                val ref = db.collection("properties").document()
                batch.set(ref, sample.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(samples.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "properties")
            Result.failure(e)
        }
    }
}
