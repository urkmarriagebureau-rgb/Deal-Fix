package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdModelType
import com.example.data.model.AdStatus
import com.example.data.model.AdminActivityLog
import com.example.data.model.Advertisement
import com.example.data.model.ComplaintStatus
import com.example.data.model.CustomerComplaint
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceLocation
import com.example.data.model.PaymentStatus
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.ProfileStatus
import com.example.data.model.RefundStatus
import com.example.data.model.UserProfile
import com.example.data.model.VerificationRequest
import com.example.data.model.VerificationStatus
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

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val whatsAppService: WhatsAppCloudService = WhatsAppCloudService()
) {
    private fun requireAdminEmail(): String {
        val user = auth.currentUser
        check(AuthHelper.isAuthorizedAdmin(user)) {
            "Access Denied: Only verified ${AuthHelper.SUPER_ADMIN_EMAIL} is authorized for Super Admin actions."
        }
        return user!!.email!!
    }

    private fun <T> Flow<T>.adminFlowGuard(path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && AuthHelper.isAuthorizedAdmin(auth.currentUser)) {
            handleFirestoreError(toLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("users").snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .adminFlowGuard("users")
        )
    }

    fun observeAllAdvertisements(): Flow<List<Advertisement>> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("advertisements").snapshots()
                .map { snap -> snap.toObjects(Advertisement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .adminFlowGuard("advertisements")
        )
    }

    fun observeAllTransactions(): Flow<List<PaymentTransaction>> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("transactions").snapshots()
                .map { snap -> snap.toObjects(PaymentTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .adminFlowGuard("transactions")
        )
    }

    fun observeAllVerifications(): Flow<List<VerificationRequest>> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("verification_requests").snapshots()
                .map { snap -> snap.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .adminFlowGuard("verification_requests")
        )
    }

    fun observeAllWhatsAppLogs(): Flow<List<WhatsAppLog>> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("whatsapp_logs").snapshots()
                .map { snap -> snap.toObjects(WhatsAppLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .adminFlowGuard("whatsapp_logs")
        )
    }

    fun observeAllCategories(): Flow<List<MarketplaceCategory>> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("categories").snapshots()
                .map { snap -> snap.toObjects(MarketplaceCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .adminFlowGuard("categories")
        )
    }

    fun observeAllLocations(): Flow<List<MarketplaceLocation>> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("locations").snapshots()
                .map { snap -> snap.toObjects(MarketplaceLocation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .adminFlowGuard("locations")
        )
    }

    fun observeAllComplaints(): Flow<List<CustomerComplaint>> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("complaints").snapshots()
                .map { snap -> snap.toObjects(CustomerComplaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .adminFlowGuard("complaints")
        )
    }

    fun observeAdminLogs(): Flow<List<AdminActivityLog>> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("admin_logs").snapshots()
                .map { snap ->
                    snap.toObjects(AdminActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .adminFlowGuard("admin_logs")
        )
    }

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        requireAdminEmail()
        emitAll(
            db.collection("app_config").document("platform_settings").snapshots()
                .map { snap -> snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: PlatformConfig() }
                .adminFlowGuard("app_config/platform_settings")
        )
    }

    private fun newLogMap(
        action: String,
        adminEmail: String,
        affectedId: String,
        previousStatus: String,
        newStatus: String,
        reason: String
    ): Map<String, Any> = mapOf(
        "action" to action.take(60),
        "adminEmail" to adminEmail,
        "affectedId" to affectedId.take(128),
        "previousStatus" to previousStatus.take(60),
        "newStatus" to newStatus.take(60),
        "reason" to reason.take(400),
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun newLogId(): String = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    suspend fun logAdminSessionEvent(action: String, reason: String): Result<Unit> = runAdminMutation("admin_logs") { adminEmail ->
        val uid = auth.currentUser?.uid ?: "admin"
        db.collection("admin_logs").document(newLogId()).set(
            newLogMap(
                action = action,
                adminEmail = adminEmail,
                affectedId = uid,
                previousStatus = if (action == "ADMIN_LOGIN") "LOGGED_OUT" else "LOGGED_IN",
                newStatus = if (action == "ADMIN_LOGIN") "LOGGED_IN" else "LOGGED_OUT",
                reason = reason
            )
        ).await()
    }

    suspend fun activateProfile(profile: UserProfile, reason: String): Result<Unit> = runAdminMutation("users/${profile.userId}") { adminEmail ->
        val batch = db.batch()
        batch.update(
            db.collection("users").document(profile.userId),
            mapOf(
                "profileStatus" to ProfileStatus.ACTIVE.name,
                "suspensionReason" to "",
                "statusUpdatedBy" to adminEmail,
                "statusUpdatedAtMillis" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("admin_logs").document(newLogId()),
            newLogMap("PROFILE_ACTIVATE", adminEmail, profile.memberId, profile.profileStatus, ProfileStatus.ACTIVE.name, reason)
        )
        batch.commit().await()
    }

    suspend fun suspendProfile(profile: UserProfile, reason: String, sellerAds: List<Advertisement>): Result<Unit> =
        runAdminMutation("users/${profile.userId}") { adminEmail ->
            val batch = db.batch()
            batch.update(
                db.collection("users").document(profile.userId),
                mapOf(
                    "profileStatus" to ProfileStatus.SUSPENDED.name,
                    "suspensionReason" to reason.take(300),
                    "statusUpdatedBy" to adminEmail,
                    "statusUpdatedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            sellerAds.filter { it.sellerUid == profile.userId && it.status == AdStatus.ACTIVE.name }.forEach { ad ->
                batch.update(
                    db.collection("advertisements").document(ad.id),
                    mapOf(
                        "status" to AdStatus.SUSPENDED.name,
                        "suspensionReason" to "Seller account suspended: $reason".take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("PROFILE_SUSPEND", adminEmail, profile.memberId, profile.profileStatus, ProfileStatus.SUSPENDED.name, reason)
            )
            batch.commit().await()
        }

    suspend fun deleteAndAnonymizeProfile(profile: UserProfile, reason: String, sellerAds: List<Advertisement>): Result<Unit> =
        runAdminMutation("users/${profile.userId}") { adminEmail ->
            // Anonymize PII while retaining memberId/financial reference integrity
            val batch = db.batch()
            batch.update(
                db.collection("users").document(profile.userId),
                mapOf(
                    "displayName" to "Deleted Member",
                    "email" to "deleted_${profile.memberId.lowercase()}@anonymized.local",
                    "mobileNumber" to "0000000000",
                    "photoUrl" to "",
                    "businessName" to "",
                    "businessAddress" to "",
                    "profileStatus" to ProfileStatus.DELETED.name,
                    "suspensionReason" to reason.take(300),
                    "statusUpdatedBy" to adminEmail,
                    "statusUpdatedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            sellerAds.filter { it.sellerUid == profile.userId && it.status != AdStatus.DELETED.name }.forEach { ad ->
                batch.update(
                    db.collection("advertisements").document(ad.id),
                    mapOf(
                        "status" to AdStatus.DELETED.name,
                        "suspensionReason" to "Account deleted: $reason".take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("PROFILE_DELETE", adminEmail, profile.memberId, profile.profileStatus, ProfileStatus.DELETED.name, reason)
            )
            batch.commit().await()
        }

    suspend fun updateAdvertisementStatus(ad: Advertisement, newStatus: AdStatus, reason: String, actionName: String): Result<Unit> =
        runAdminMutation("advertisements/${ad.id}") { adminEmail ->
            val batch = db.batch()
            batch.update(
                db.collection("advertisements").document(ad.id),
                mapOf(
                    "status" to newStatus.name,
                    "suspensionReason" to if (newStatus == AdStatus.SUSPENDED || newStatus == AdStatus.DELETED) reason.take(300) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap(actionName, adminEmail, ad.id, ad.status, newStatus.name, reason)
            )
            batch.commit().await()
        }

    suspend fun setAdvertisementFeatured(ad: Advertisement, featured: Boolean, reason: String): Result<Unit> =
        runAdminMutation("advertisements/${ad.id}") { adminEmail ->
            val batch = db.batch()
            batch.update(
                db.collection("advertisements").document(ad.id),
                mapOf(
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap(if (featured) "AD_FEATURE" else "AD_UNFEATURE", adminEmail, ad.id, ad.featured.toString(), featured.toString(), reason)
            )
            batch.commit().await()
        }

    suspend fun editAdvertisement(ad: Advertisement, title: String, price: Double, priceLabel: String, category: String, description: String): Result<Unit> =
        runAdminMutation("advertisements/${ad.id}") { adminEmail ->
            val batch = db.batch()
            batch.update(
                db.collection("advertisements").document(ad.id),
                mapOf(
                    "title" to title.trim(),
                    "price" to price.coerceAtLeast(0.0),
                    "priceLabel" to priceLabel.trim(),
                    "category" to category.trim(),
                    "description" to description.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("AD_EDIT", adminEmail, ad.id, ad.title, title.trim(), "Admin edited advertisement details")
            )
            batch.commit().await()
        }

    suspend fun approveRefund(tx: PaymentTransaction, refundAmount: Double, reason: String): Result<Unit> =
        runAdminMutation("transactions/${tx.id}") { adminEmail ->
            val clamped = refundAmount.coerceIn(0.0, tx.amount)
            val isFull = clamped >= tx.amount
            val newPayStatus = if (isFull) PaymentStatus.REFUNDED.name else PaymentStatus.PARTIALLY_REFUNDED.name
            val newRefundStatus = if (isFull) RefundStatus.REFUNDED.name else RefundStatus.PARTIALLY_REFUNDED.name
            val batch = db.batch()
            batch.update(
                db.collection("transactions").document(tx.id),
                mapOf(
                    "paymentStatus" to newPayStatus,
                    "refundStatus" to newRefundStatus,
                    "refundAmount" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("REFUND_APPROVE", adminEmail, tx.id, tx.paymentStatus, newPayStatus, "INR $clamped: $reason")
            )
            batch.commit().await()
        }

    suspend fun reviewVerification(req: VerificationRequest, approve: Boolean, notes: String, userAds: List<Advertisement>): Result<Unit> =
        runAdminMutation("verification_requests/${req.id}") { adminEmail ->
            val newStatus = if (approve) VerificationStatus.APPROVED.name else VerificationStatus.REJECTED.name
            val batch = db.batch()
            batch.update(
                db.collection("verification_requests").document(req.id),
                mapOf(
                    "status" to newStatus,
                    "reviewedBy" to adminEmail,
                    "reviewNotes" to notes.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                batch.update(
                    db.collection("users").document(req.userId),
                    mapOf(
                        "businessVerified" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                userAds.filter { it.sellerUid == req.userId && it.modelType == AdModelType.BUSINESS.name }.forEach { ad ->
                    batch.update(
                        db.collection("advertisements").document(ad.id),
                        mapOf(
                            "businessVerified" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap(if (approve) "BUSINESS_VERIFY_APPROVE" else "BUSINESS_VERIFY_REJECT", adminEmail, req.memberId, req.status, newStatus, notes)
            )
            batch.commit().await()
        }

    suspend fun savePlatformConfig(config: PlatformConfig, action: String, reason: String): Result<Unit> =
        runAdminMutation("app_config/platform_settings") { adminEmail ->
            val batch = db.batch()
            batch.set(db.collection("app_config").document("platform_settings"), config.toWriteMap())
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap(action, adminEmail, "platform_settings", "UPDATED", "ACTIVE", reason)
            )
            batch.commit().await()
        }

    suspend fun retryWhatsAppLog(log: WhatsAppLog, config: PlatformConfig): Result<WhatsAppDeliveryStatus> {
        val adminEmail = try {
            requireAdminEmail()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val parts = log.cityState.split(",").map { it.trim() }
            val syntheticProfile = UserProfile(
                userId = log.userId,
                memberId = log.memberId,
                displayName = log.userName,
                mobileNumber = log.mobileNumber,
                mobileVerified = true,
                whatsappConsent = true,
                city = parts.getOrElse(0) { "India" },
                state = parts.getOrElse(1) { "" }
            )
            val result = whatsAppService.sendWelcomeMessage(syntheticProfile, config)
            val batch = db.batch()
            batch.update(
                db.collection("whatsapp_logs").document(log.id),
                mapOf(
                    "deliveryStatus" to result.status.name,
                    "gatewayMessageId" to (result.gatewayMessageId ?: ""),
                    "errorReason" to (result.errorReason ?: ""),
                    "retryCount" to (log.retryCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("WHATSAPP_RETRY", adminEmail, log.memberId, log.deliveryStatus, result.status.name, result.errorReason ?: "Retried dispatch")
            )
            batch.commit().await()
            Result.success(result.status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "whatsapp_logs/${log.id}")
            Result.failure(e)
        }
    }

    suspend fun addCategory(modelType: AdModelType, name: String): Result<Unit> =
        runAdminMutation("categories") { adminEmail ->
            val id = "cat_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val batch = db.batch()
            batch.set(
                db.collection("categories").document(id),
                mapOf(
                    "modelType" to modelType.name,
                    "name" to name.trim(),
                    "active" to true,
                    "sortOrder" to 10L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("CATEGORY_MODIFY", adminEmail, id, "NONE", "ACTIVE", "Added ${modelType.name} category: $name")
            )
            batch.commit().await()
        }

    suspend fun toggleCategory(cat: MarketplaceCategory): Result<Unit> =
        runAdminMutation("categories/${cat.id}") { adminEmail ->
            val batch = db.batch()
            batch.update(
                db.collection("categories").document(cat.id),
                mapOf("active" to !cat.active, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("CATEGORY_MODIFY", adminEmail, cat.id, cat.active.toString(), (!cat.active).toString(), "Toggled ${cat.name}")
            )
            batch.commit().await()
        }

    suspend fun addLocation(state: String, district: String, city: String, locality: String): Result<Unit> =
        runAdminMutation("locations") { adminEmail ->
            val id = "loc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val batch = db.batch()
            batch.set(
                db.collection("locations").document(id),
                mapOf(
                    "state" to state.trim(),
                    "district" to district.trim(),
                    "city" to city.trim(),
                    "locality" to locality.trim(),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("LOCATION_MODIFY", adminEmail, id, "NONE", "ACTIVE", "Added $locality, $city, $state")
            )
            batch.commit().await()
        }

    suspend fun toggleLocation(loc: MarketplaceLocation): Result<Unit> =
        runAdminMutation("locations/${loc.id}") { adminEmail ->
            val batch = db.batch()
            batch.update(
                db.collection("locations").document(loc.id),
                mapOf("active" to !loc.active, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("LOCATION_MODIFY", adminEmail, loc.id, loc.active.toString(), (!loc.active).toString(), "Toggled ${loc.city}")
            )
            batch.commit().await()
        }

    suspend fun resolveComplaint(complaint: CustomerComplaint, newStatus: ComplaintStatus, reply: String): Result<Unit> =
        runAdminMutation("complaints/${complaint.id}") { adminEmail ->
            val batch = db.batch()
            batch.update(
                db.collection("complaints").document(complaint.id),
                mapOf(
                    "status" to newStatus.name,
                    "adminReply" to reply.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(newLogId()),
                newLogMap("COMPLAINT_UPDATE", adminEmail, complaint.id, complaint.status, newStatus.name, reply)
            )
            batch.commit().await()
        }

    suspend fun seedCatalogMetadataIfEmpty(): Result<Unit> = runAdminMutation("categories") { _ ->
        val catSnap = db.collection("categories").limit(1).get().await()
        if (catSnap.isEmpty) {
            val batch = db.batch()
            val defaults = listOf(
                AdModelType.PRODUCT to listOf("Vehicles", "Mobiles", "Electronics", "Furniture", "Properties", "Machinery", "Other Products"),
                AdModelType.BUSINESS to listOf("Local Shops", "Dealers & Distributors", "Manufacturers", "Service Centres", "Professional Businesses", "Companies & Contractors"),
                AdModelType.SERVICE to listOf("Electricians", "Plumbers", "AC Technicians", "Refrigerator Technicians", "Washing Machine Technicians", "Mobile & Computer Repair", "Car & Bike Mechanics", "Civil Contractors", "Painters", "Carpenters", "Home Maintenance", "Industrial Maintenance")
            )
            var order = 1L
            defaults.forEach { (model, names) ->
                names.forEach { name ->
                    val id = "cat_${model.name.lowercase()}_${order}"
                    batch.set(
                        db.collection("categories").document(id),
                        mapOf(
                            "modelType" to model.name,
                            "name" to name,
                            "active" to true,
                            "sortOrder" to order++,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            val defaultLocations = listOf(
                listOf("Maharashtra", "Pune", "Pune", "Kothrud"),
                listOf("Maharashtra", "Mumbai Suburban", "Mumbai", "Andheri West"),
                listOf("Delhi", "New Delhi", "New Delhi", "Connaught Place"),
                listOf("Karnataka", "Bengaluru Urban", "Bengaluru", "Indiranagar"),
                listOf("Telangana", "Hyderabad", "Hyderabad", "Madhapur"),
                listOf("Tamil Nadu", "Chennai", "Chennai", "T. Nagar"),
                listOf("Gujarat", "Ahmedabad", "Ahmedabad", "Navrangpura"),
                listOf("Uttar Pradesh", "Lucknow", "Lucknow", "Gomti Nagar")
            )
            defaultLocations.forEachIndexed { idx, parts ->
                batch.set(
                    db.collection("locations").document("loc_init_${idx + 1}"),
                    mapOf(
                        "state" to parts[0],
                        "district" to parts[1],
                        "city" to parts[2],
                        "locality" to parts[3],
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(db.collection("app_config").document("platform_settings"), PlatformConfig().toWriteMap())
            batch.commit().await()
        }
    }

    private suspend inline fun runAdminMutation(path: String, block: (String) -> Unit): Result<Unit> {
        val adminEmail = try {
            requireAdminEmail()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            block(adminEmail)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
