package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdModelType
import com.example.data.model.AdStatus
import com.example.data.model.Advertisement
import com.example.data.model.BoostPlan
import com.example.data.model.CustomerComplaint
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceLocation
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentProductType
import com.example.data.model.PaymentStatus
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.ProfileStatus
import com.example.data.model.RefundStatus
import com.example.data.model.Review
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserType
import com.example.data.model.VerificationRequest
import com.example.data.model.WhatsAppDeliveryStatus
import com.example.data.model.WhatsAppLog
import com.example.data.whatsapp.WhatsAppCloudService
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
import java.util.UUID

class BharatMarketRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val whatsAppService: WhatsAppCloudService = WhatsAppCloudService()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operationType, path)
        }
        throw error
    }

    fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Auth session mismatch" }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.GET, docRef.path)
        )
    }

    fun observeActiveAdvertisements(): Flow<List<Advertisement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("advertisements")
                .whereEqualTo("status", AdStatus.ACTIVE.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Advertisement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<Advertisement> { it.featured }.thenByDescending { it.boostExpiryMillis }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .logFirestoreErrors(uid, OperationType.LIST, "advertisements")
        )
    }

    fun observeMyAdvertisements(uid: String): Flow<List<Advertisement>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("advertisements")
                .whereEqualTo("sellerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Advertisement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "advertisements")
        )
    }

    fun observeMyTransactions(uid: String): Flow<List<PaymentTransaction>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "transactions")
        )
    }

    fun observeMyVerifications(uid: String): Flow<List<VerificationRequest>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("verification_requests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "verification_requests")
        )
    }

    fun observeMyComplaints(uid: String): Flow<List<CustomerComplaint>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("complaints")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomerComplaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "complaints")
        )
    }

    fun observeCategories(): Flow<List<MarketplaceCategory>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("categories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketplaceCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                        .sortedBy { it.sortOrder }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "categories")
        )
    }

    fun observeLocations(): Flow<List<MarketplaceLocation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("locations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketplaceLocation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "locations")
        )
    }

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val uid = requireUserId()
        val ref = db.collection("app_config").document("platform_settings")
        emitAll(
            ref.snapshots()
                .map { snap ->
                    snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformConfig()
                }
                .logFirestoreErrors(uid, OperationType.GET, ref.path)
        )
    }

    fun observeReviews(adId: String): Flow<List<Review>> = flow {
        val uid = requireUserId()
        val path = "advertisements/$adId/reviews"
        emitAll(
            db.collection("advertisements").document(adId).collection("reviews")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun registerMemberProfile(
        displayName: String,
        email: String,
        emailOtpVerified: Boolean,
        mobileNumber: String,
        mobileVerified: Boolean,
        whatsappConsent: Boolean,
        userType: UserType,
        state: String,
        district: String,
        city: String,
        locality: String,
        businessName: String?,
        businessAddress: String?,
        photoUrl: String?,
        platformConfig: PlatformConfig
    ): Result<WhatsAppDeliveryStatus?> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("users").document(uid)
        return try {
            val memberId = "DFBM${(10000..99999).random()}"
            val profile = UserProfile(
                userId = uid,
                memberId = memberId,
                displayName = displayName.trim(),
                email = email.trim(),
                emailOtpVerified = emailOtpVerified,
                mobileNumber = mobileNumber.trim(),
                mobileVerified = mobileVerified,
                whatsappConsent = whatsappConsent,
                welcomeMessageSent = false,
                photoUrl = photoUrl,
                userType = userType.name,
                state = state.trim(),
                district = district.trim(),
                city = city.trim(),
                locality = locality.trim(),
                businessName = businessName?.trim(),
                businessAddress = businessAddress?.trim()
            )
            docRef.set(profile.toCreateMap()).await()

            var waStatus: WhatsAppDeliveryStatus? = null
            if (platformConfig.autoWelcomeEnabled && mobileVerified && whatsappConsent) {
                val result = whatsAppService.sendWelcomeMessage(profile, platformConfig)
                waStatus = result.status
                val logId = "wa_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val waLog = WhatsAppLog(
                    userId = uid,
                    memberId = memberId,
                    userName = profile.displayName,
                    mobileNumber = profile.mobileNumber,
                    cityState = "${profile.city}, ${profile.state}",
                    templateName = WhatsAppCloudService.TEMPLATE_NAME,
                    messageBody = result.formattedMessage,
                    senderNumber = WhatsAppCloudService.CONFIGURED_SENDER_NUMBER,
                    deliveryStatus = result.status.name,
                    gatewayMessageId = result.gatewayMessageId,
                    errorReason = result.errorReason,
                    retryCount = 0L
                )
                db.collection("whatsapp_logs").document(logId).set(waLog.toCreateMap()).await()
                if (result.status == WhatsAppDeliveryStatus.SENT) {
                    docRef.update(
                        mapOf(
                            "welcomeMessageSent" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(waStatus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncExpiredSubscriptionIfNeeded(profile: UserProfile): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val effective = profile.effectiveSubscriptionStatus()
        if (effective.name == profile.subscriptionStatus) return Result.success(Unit)
        val docRef = db.collection("users").document(uid)
        return try {
            docRef.update(
                mapOf(
                    "subscriptionStatus" to effective.name,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun activateFreeTrial(
        profile: UserProfile,
        platformConfig: PlatformConfig
    ): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (profile.resolvedProfileStatus() != ProfileStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Only ACTIVE profiles can start a free trial."))
        }
        if (!platformConfig.freeTrialEnabled) {
            return Result.failure(IllegalStateException("Free trial is currently disabled by administrator."))
        }
        if (profile.freeTrialUsed) {
            return Result.failure(IllegalStateException("Free trial has already been used for this account."))
        }
        val now = System.currentTimeMillis()
        val trialDays = platformConfig.freeTrialDays.coerceIn(1L, 365L)
        val expiryMillis = now + trialDays * 86400000L
        val docRef = db.collection("users").document(uid)
        return try {
            docRef.update(
                mapOf(
                    "freeTrialUsed" to true,
                    "freeTrialStartMillis" to now,
                    "freeTrialExpiryMillis" to expiryMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(expiryMillis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishAdvertisement(
        profile: UserProfile,
        modelType: AdModelType,
        condition: com.example.data.model.ProductCondition,
        title: String,
        description: String,
        category: String,
        price: Double,
        priceLabel: String,
        imageUri: String?,
        state: String,
        district: String,
        city: String,
        locality: String,
        businessAddress: String?,
        validityDays: Long,
        platformConfig: PlatformConfig,
        existingTrialListingsCount: Int
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (profile.resolvedProfileStatus() != ProfileStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Your profile is ${profile.profileStatus}. Suspended or deleted accounts cannot publish advertisements."))
        }
        val now = System.currentTimeMillis()
        val hasPaid = profile.hasValidPaidMembership(now)
        var startTrialNow = false
        var trialExpiryToSet = profile.freeTrialExpiryMillis
        val effectiveDays: Long
        val adExpiryMillis: Long
        val isTrialAd: Boolean

        if (hasPaid) {
            isTrialAd = false
            effectiveDays = validityDays.coerceIn(1L, 365L)
            adExpiryMillis = now + effectiveDays * 86400000L
        } else {
            if (!platformConfig.freeTrialEnabled) {
                return Result.failure(IllegalStateException("Please activate a membership plan in Account to publish listings."))
            }
            val maxTrialDays = platformConfig.freeTrialDays.coerceIn(1L, 365L)
            if (!profile.freeTrialUsed) {
                startTrialNow = true
                isTrialAd = true
                effectiveDays = validityDays.coerceIn(1L, maxTrialDays)
                trialExpiryToSet = now + maxTrialDays * 86400000L
                adExpiryMillis = now + effectiveDays * 86400000L
            } else if (profile.isFreeTrialActive(now)) {
                if (existingTrialListingsCount >= platformConfig.freeTrialMaxListings) {
                    return Result.failure(
                        IllegalStateException(
                            "Free trial limit of ${platformConfig.freeTrialMaxListings} listings reached. Activate a paid plan to post more."
                        )
                    )
                }
                isTrialAd = true
                effectiveDays = validityDays.coerceIn(1L, maxTrialDays)
                adExpiryMillis = minOf(profile.freeTrialExpiryMillis, now + effectiveDays * 86400000L)
            } else {
                return Result.failure(IllegalStateException("Your free trial has expired. Please activate a paid membership plan in Account."))
            }
        }

        val adId = "ad_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docRef = db.collection("advertisements").document(adId)
        return try {
            val ad = Advertisement(
                sellerUid = uid,
                sellerMemberId = profile.memberId,
                sellerName = profile.displayName,
                sellerPhone = profile.mobileNumber,
                modelType = modelType.name,
                condition = condition.name,
                title = title.trim(),
                description = description.trim(),
                category = category.trim(),
                price = price.coerceAtLeast(0.0),
                priceLabel = priceLabel.trim(),
                imageUri = imageUri?.take(480),
                state = state.trim(),
                district = district.trim(),
                city = city.trim(),
                locality = locality.trim(),
                businessAddress = businessAddress?.trim(),
                status = AdStatus.ACTIVE.name,
                expiryMillis = adExpiryMillis,
                isFreeTrialListing = isTrialAd,
                validityDays = effectiveDays
            )
            if (startTrialNow) {
                val batch = db.batch()
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "freeTrialUsed" to true,
                        "freeTrialStartMillis" to now,
                        "freeTrialExpiryMillis" to trialExpiryToSet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(docRef, ad.toCreateMap())
                batch.commit().await()
            } else {
                docRef.set(ad.toCreateMap()).await()
            }
            Result.success(adId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun purchaseSubscriptionPlan(
        profile: UserProfile,
        plan: SubscriptionPlan,
        amount: Double,
        days: Int,
        paymentMethod: PaymentMethod,
        gatewayFeePercent: Double
    ): Result<PaymentTransaction> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val gatewayRef = "pay_DF${System.currentTimeMillis().toString().takeLast(8)}"
        val fee = (amount * (gatewayFeePercent / 100.0)).let { kotlin.math.round(it * 100.0) / 100.0 }
        val expiry = System.currentTimeMillis() + days.toLong() * 86400000L

        val tx = PaymentTransaction(
            id = txId,
            userId = uid,
            memberId = profile.memberId,
            memberName = profile.displayName,
            productType = PaymentProductType.SUBSCRIPTION.name,
            planName = plan.label,
            amount = amount,
            gatewayCharges = fee,
            refundAmount = 0.0,
            paymentMethod = paymentMethod.name,
            paymentGateway = "RAZORPAY",
            gatewayReference = gatewayRef,
            paymentStatus = PaymentStatus.SUCCESSFUL.name,
            refundStatus = RefundStatus.NONE.name,
            state = profile.state,
            city = profile.city
        )

        return try {
            val batch = db.batch()
            val txRef = db.collection("transactions").document(txId)
            val userRef = db.collection("users").document(uid)
            batch.set(txRef, tx.toCreateMap())
            batch.update(
                userRef,
                mapOf(
                    "subscriptionPlan" to plan.name,
                    "subscriptionStatus" to SubscriptionStatus.ACTIVE.name,
                    "subscriptionExpiryMillis" to expiry,
                    "lastTransactionId" to txId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(tx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions/$txId")
            Result.failure(e)
        }
    }

    suspend fun purchaseAdUpgrade(
        profile: UserProfile,
        ad: Advertisement,
        productType: PaymentProductType,
        planName: String,
        amount: Double,
        boostPlan: BoostPlan,
        makeFeatured: Boolean,
        paymentMethod: PaymentMethod,
        gatewayFeePercent: Double
    ): Result<PaymentTransaction> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val gatewayRef = "pay_AD${System.currentTimeMillis().toString().takeLast(8)}"
        val fee = (amount * (gatewayFeePercent / 100.0)).let { kotlin.math.round(it * 100.0) / 100.0 }
        val tx = PaymentTransaction(
            id = txId,
            userId = uid,
            memberId = profile.memberId,
            memberName = profile.displayName,
            productType = productType.name,
            planName = planName,
            amount = amount,
            gatewayCharges = fee,
            refundAmount = 0.0,
            paymentMethod = paymentMethod.name,
            paymentGateway = "RAZORPAY",
            gatewayReference = gatewayRef,
            paymentStatus = PaymentStatus.SUCCESSFUL.name,
            refundStatus = RefundStatus.NONE.name,
            state = profile.state,
            city = profile.city,
            targetAdId = ad.id
        )

        return try {
            val batch = db.batch()
            batch.set(db.collection("transactions").document(txId), tx.toCreateMap())
            val adUpdates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (makeFeatured) adUpdates["featured"] = true
            if (boostPlan != BoostPlan.NONE) {
                adUpdates["boostPlan"] = boostPlan.name
                adUpdates["boostExpiryMillis"] = System.currentTimeMillis() + boostPlan.days.toLong() * 86400000L
            }
            batch.update(db.collection("advertisements").document(ad.id), adUpdates)
            batch.commit().await()
            Result.success(tx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "advertisements/${ad.id}")
            Result.failure(e)
        }
    }

    suspend fun submitBusinessVerification(
        profile: UserProfile,
        businessName: String,
        documentType: String,
        documentNumber: String,
        documentNotes: String,
        feeAmount: Double,
        paymentMethod: PaymentMethod,
        gatewayFeePercent: Double
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val reqId = "ver_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val fee = (feeAmount * (gatewayFeePercent / 100.0)).let { kotlin.math.round(it * 100.0) / 100.0 }
        val tx = PaymentTransaction(
            id = txId,
            userId = uid,
            memberId = profile.memberId,
            memberName = profile.displayName,
            productType = PaymentProductType.VERIFICATION.name,
            planName = "Verified Business Badge Application",
            amount = feeAmount,
            gatewayCharges = fee,
            refundAmount = 0.0,
            paymentMethod = paymentMethod.name,
            paymentGateway = "RAZORPAY",
            gatewayReference = "pay_VR${System.currentTimeMillis().toString().takeLast(8)}",
            paymentStatus = PaymentStatus.SUCCESSFUL.name,
            refundStatus = RefundStatus.NONE.name,
            state = profile.state,
            city = profile.city
        )
        val verification = VerificationRequest(
            userId = uid,
            memberId = profile.memberId,
            businessName = businessName.trim(),
            documentType = documentType.trim(),
            documentNumber = documentNumber.trim(),
            documentNotes = documentNotes.trim(),
            transactionId = txId,
            paymentVerified = true
        )
        return try {
            val batch = db.batch()
            batch.set(db.collection("transactions").document(txId), tx.toCreateMap())
            batch.set(db.collection("verification_requests").document(reqId), verification.toCreateMap())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "verification_requests/$reqId")
            Result.failure(e)
        }
    }

    suspend fun addReview(ad: Advertisement, reviewerName: String, rating: Int, comment: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val reviewId = "rev_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val newCount = ad.reviewCount + 1L
        val newRating = ((ad.rating * ad.reviewCount) + rating) / newCount.toDouble()
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("advertisements").document(ad.id).collection("reviews").document(reviewId),
                mapOf(
                    "reviewerUid" to uid,
                    "reviewerName" to reviewerName.trim(),
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "comment" to comment.trim(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("advertisements").document(ad.id),
                mapOf(
                    "rating" to (kotlin.math.round(newRating * 10.0) / 10.0),
                    "reviewCount" to newCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "advertisements/${ad.id}/reviews/$reviewId")
            Result.failure(e)
        }
    }

    suspend fun submitComplaint(
        profile: UserProfile,
        subject: String,
        description: String,
        relatedAdId: String? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val compId = "cmp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val complaint = CustomerComplaint(
            userId = uid,
            memberId = profile.memberId,
            userName = profile.displayName,
            subject = subject.trim(),
            description = description.trim(),
            relatedAdId = relatedAdId?.takeIf { it.isNotBlank() }
        )
        return try {
            db.collection("complaints").document(compId).set(complaint.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "complaints/$compId")
            Result.failure(e)
        }
    }
}
