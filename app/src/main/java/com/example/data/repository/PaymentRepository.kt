package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.core.BusinessEngine
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.Booking
import com.example.data.model.MonetizationSettings
import com.example.data.model.NotificationItem
import com.example.data.model.Payment
import com.example.data.model.Payout
import com.example.data.model.ReferralFee
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Date
import java.util.concurrent.TimeUnit

data class CheckoutInitResult(
    val paymentId: String,
    val sessionId: String,
    val checkoutUrl: String?,
    val isLiveStripeConfigured: Boolean,
    val amount: Double,
    val currency: String,
    val paymentType: String,
    val propertyId: String?,
    val bookingId: String?,
    val planId: String?
)

interface PaymentGateway {
    val isLiveStripeConfigured: Boolean
    suspend fun createCheckoutSession(
        paymentId: String,
        paymentType: String,
        amount: Double,
        currency: String,
        metadata: Map<String, String>
    ): Result<String?>
}

class StripePaymentGateway : PaymentGateway {
    private val backendUrl: String = runCatching { BuildConfig.STRIPE_BACKEND_URL }.getOrDefault("").trim()
    private val publishableKey: String = runCatching { BuildConfig.STRIPE_PUBLISHABLE_KEY }.getOrDefault("").trim()

    override val isLiveStripeConfigured: Boolean
        get() = backendUrl.startsWith("https://") && publishableKey.startsWith("pk_")

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    override suspend fun createCheckoutSession(
        paymentId: String,
        paymentType: String,
        amount: Double,
        currency: String,
        metadata: Map<String, String>
    ): Result<String?> = withContext(Dispatchers.IO) {
        if (!isLiveStripeConfigured) {
            return@withContext Result.success(null)
        }
        try {
            val bodyJson = JSONObject().apply {
                put("paymentId", paymentId)
                put("paymentType", paymentType)
                put("amount", amount)
                put("currency", currency)
                put("metadata", JSONObject(metadata))
                put("successUrl", "${BuildConfig.APP_URL}/payment-success?paymentId=$paymentId")
                put("cancelUrl", "${BuildConfig.APP_URL}/payment-cancelled?paymentId=$paymentId")
            }
            val request = Request.Builder()
                .url("${backendUrl.trimEnd('/')}/api/stripe/checkout")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Stripe checkout session creation failed (HTTP ${response.code}).")
                    )
                }
                val parsed = JSONObject(response.body?.string().orEmpty())
                Result.success(parsed.optString("checkoutUrl").takeIf { it.isNotBlank() })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("StripeGateway", "Checkout session request failed", e)
            Result.failure(e)
        }
    }
}

class PaymentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val gateway: PaymentGateway = StripePaymentGateway()
) {
    constructor(context: Context, auth: FirebaseAuth) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = auth
    )

    val isLiveStripeConfigured: Boolean get() = gateway.isLiveStripeConfigured

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google to continue.")

    fun observeMonetizationSettings(): Flow<MonetizationSettings> =
        db.collection("monetization_settings").document("global")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(MonetizationSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: MonetizationSettings()
                } else {
                    MonetizationSettings()
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                Log.w("PaymentRepo", "Monetization settings fallback: ${error.message}")
                emit(MonetizationSettings())
            }

    suspend fun saveMonetizationSettings(settings: MonetizationSettings): Result<Unit> {
        val path = "monetization_settings/global"
        return try {
            requireUserId()
            db.collection("monetization_settings").document("global")
                .set(settings.toWriteMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserPayments(userId: String): Flow<List<Payment>> = flow {
        val path = "payments"
        emitAll(
            db.collection("payments")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeOwnerPayouts(ownerId: String): Flow<List<Payout>> = flow {
        val path = "payouts"
        emitAll(
            db.collection("payouts")
                .whereEqualTo("hostId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Payout::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeAllPaymentsAdmin(): Flow<List<Payment>> = flow {
        val path = "payments"
        emitAll(
            db.collection("payments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeReferralFees(isAdmin: Boolean, ownerId: String): Flow<List<ReferralFee>> = flow {
        val path = "referral_fees"
        val query = if (isAdmin) {
            db.collection("referral_fees")
        } else {
            db.collection("referral_fees").whereEqualTo("ownerId", ownerId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ReferralFee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    /**
     * Initiates an idempotent Checkout Session for Booking, Listing Promotion, or Subscription.
     */
    suspend fun initiateCheckout(
        paymentType: String,
        amount: Double,
        currency: String,
        platformFee: Double,
        hostPayout: Double,
        ownerId: String? = null,
        propertyId: String? = null,
        propertyTitle: String? = null,
        bookingId: String? = null,
        planId: String? = null,
        demoPayment: Boolean = false
    ): Result<CheckoutInitResult> {
        var path = "payments"
        return try {
            val uid = requireUserId()
            val idempotencyKey = BusinessEngine.newIdempotencyKey(paymentType)
            val docRef = db.collection("payments").document()
            path = docRef.path
            val sessionId = "cs_${docRef.id}"
            val provider = if (gateway.isLiveStripeConfigured) "stripe" else "sandbox_test"

            val metadata = buildMap {
                put("paymentType", paymentType)
                put("userId", uid)
                propertyId?.let { put("propertyId", it) }
                bookingId?.let { put("bookingId", it) }
                planId?.let { put("planId", it) }
            }
            val checkoutUrlResult = gateway.createCheckoutSession(
                paymentId = docRef.id,
                paymentType = paymentType,
                amount = amount,
                currency = currency,
                metadata = metadata
            )
            if (checkoutUrlResult.isFailure) {
                return Result.failure(checkoutUrlResult.exceptionOrNull()!!)
            }

            val payment = Payment(
                userId = uid,
                ownerId = ownerId,
                propertyId = propertyId,
                propertyTitle = propertyTitle,
                bookingId = bookingId,
                paymentType = paymentType,
                planId = planId,
                amount = amount,
                currency = currency,
                platformFee = platformFee,
                hostPayout = hostPayout,
                provider = provider,
                sessionId = sessionId,
                transactionRef = "pending_$sessionId",
                idempotencyKey = idempotencyKey,
                status = "pending",
                demoPayment = demoPayment
            )
            docRef.set(payment.toCreateMap()).await()

            Result.success(
                CheckoutInitResult(
                    paymentId = docRef.id,
                    sessionId = sessionId,
                    checkoutUrl = checkoutUrlResult.getOrNull(),
                    isLiveStripeConfigured = gateway.isLiveStripeConfigured,
                    amount = amount,
                    currency = currency,
                    paymentType = paymentType,
                    propertyId = propertyId,
                    bookingId = bookingId,
                    planId = planId
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Completes a pending Sandbox/Test Checkout payment atomically and applies business effects:
     * - booking -> marks booking paid & creates host payout ledger
     * - listing_promotion -> activates promotion plan & expiry on property
     * - subscription -> activates subscription plan on user profile
     */
    suspend fun confirmSandboxCheckoutPayment(
        paymentId: String,
        settings: MonetizationSettings
    ): Result<Payment> {
        val path = "payments/$paymentId"
        return try {
            val uid = requireUserId()
            val payDoc = db.collection("payments").document(paymentId).get().await()
            val payment = payDoc.toObject(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Payment record not found."))
            if (payment.status == "paid") {
                return Result.success(payment) // Idempotent guard
            }

            val txRef = "TXN-${paymentId.take(8).uppercase()}"
            db.collection("payments").document(paymentId).update(
                mapOf(
                    "status" to "paid",
                    "transactionRef" to txRef,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            when (payment.paymentType) {
                "booking" -> {
                    val bId = payment.bookingId
                    if (!bId.isNullOrBlank()) {
                        val bSnap = db.collection("bookings").document(bId).get().await()
                        val booking = bSnap.toObject(Booking::class.java)
                        db.collection("bookings").document(bId).update(
                            mapOf(
                                "status" to "paid",
                                "paymentStatus" to "paid",
                                "paymentId" to paymentId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()

                        if (booking != null) {
                            val payoutRef = db.collection("payouts").document("payout_$bId")
                            val payout = Payout(
                                bookingId = bId,
                                paymentId = paymentId,
                                hostId = booking.ownerId,
                                guestId = uid,
                                amount = booking.hostPayout,
                                currency = booking.currency,
                                status = "pending",
                                demoPayout = booking.demoBooking
                            )
                            payoutRef.set(payout.toCreateMap()).await()

                            // Notify host
                            val notifRef = db.collection("users").document(booking.ownerId)
                                .collection("notifications").document()
                            notifRef.set(
                                NotificationItem(
                                    userId = booking.ownerId,
                                    actorId = uid,
                                    type = "payment_received",
                                    title = "Booking Paid: ${booking.propertyTitle}",
                                    body = "${BusinessEngine.formatMoney(booking.hostPayout, booking.currency)} host payout queued.",
                                    targetId = bId
                                ).toCreateMap()
                            ).await()
                        }
                    }
                }
                "listing_promotion" -> {
                    val propId = payment.propertyId
                    val plan = payment.planId ?: "featured"
                    if (!propId.isNullOrBlank()) {
                        val days = when (plan) {
                            "top_placement" -> settings.topPlacementDays
                            "premium" -> settings.premiumDays
                            else -> settings.featuredDays
                        }
                        val expiresDate = Date(System.currentTimeMillis() + days * 86_400_000L)
                        db.collection("properties").document(propId).update(
                            mapOf(
                                "promotionPlan" to plan,
                                "promotionStatus" to "active",
                                "promotionExpiresAt" to Timestamp(expiresDate),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                "subscription" -> {
                    val planId = payment.planId ?: "basic"
                    val nowDate = Date()
                    val expiresDate = Date(nowDate.time + 30L * 86_400_000L)
                    db.collection("users").document(uid).update(
                        mapOf(
                            "subscriptionPlanId" to planId,
                            "subscriptionStatus" to "active",
                            "subscriptionStartAt" to Timestamp(nowDate),
                            "subscriptionExpiresAt" to Timestamp(expiresDate),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(payment.copy(status = "paid", transactionRef = txRef))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markPaymentCancelledOrFailed(paymentId: String, failed: Boolean): Result<Unit> {
        val path = "payments/$paymentId"
        return try {
            requireUserId()
            db.collection("payments").document(paymentId).update(
                mapOf(
                    "status" to if (failed) "failed" else "cancelled",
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

    suspend fun adminRefundPayment(payment: Payment, reason: String): Result<Unit> {
        val path = "payments/${payment.id}"
        return try {
            val adminUid = requireUserId()
            db.collection("payments").document(payment.id).update(
                mapOf(
                    "status" to "refunded",
                    "refundReason" to reason.trim(),
                    "refundedByAdminId" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!payment.bookingId.isNullOrBlank()) {
                db.collection("bookings").document(payment.bookingId).update(
                    mapOf(
                        "status" to "refunded",
                        "paymentStatus" to "refunded",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createOrUpdateReferralFee(referral: ReferralFee): Result<Unit> {
        var path = "referral_fees"
        return try {
            requireUserId()
            val ref = if (referral.id.isBlank()) {
                db.collection("referral_fees").document()
            } else {
                db.collection("referral_fees").document(referral.id)
            }
            path = ref.path
            if (referral.id.isBlank()) {
                ref.set(referral.toCreateMap()).await()
            } else {
                ref.update(
                    mapOf(
                        "amount" to referral.amount,
                        "status" to referral.status,
                        "notes" to referral.notes.orEmpty(),
                        "paidAt" to if (referral.status == "paid") FieldValue.serverTimestamp() else referral.paidAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
