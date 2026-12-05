package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserType(val label: String) {
    INDIVIDUAL("Individual Member"),
    BUSINESS("Business Member"),
    SERVICE_PROVIDER("Service Provider")
}

enum class ProfileStatus(val label: String) {
    ACTIVE("ACTIVE"),
    SUSPENDED("SUSPENDED"),
    DELETED("DELETED"),
    INACTIVE("INACTIVE")
}

enum class AdModelType(val label: String) {
    PRODUCT("Products (OLX)"),
    BUSINESS("Businesses (Justdial)"),
    SERVICE("Services (Urban)")
}

enum class ProductCondition(val label: String) {
    NEW("New"),
    USED("Used"),
    NA("N/A")
}

enum class AdStatus(val label: String) {
    ACTIVE("ACTIVE"),
    PENDING("PENDING"),
    SUSPENDED("SUSPENDED"),
    EXPIRED("EXPIRED"),
    DELETED("DELETED")
}

enum class BoostPlan(val label: String, val days: Int) {
    NONE("No Boost", 0),
    BOOST_3D("3 Days Boost", 3),
    BOOST_7D("7 Days Boost", 7),
    BOOST_15D("15 Days Boost", 15),
    BOOST_30D("30 Days Boost", 30)
}

enum class SubscriptionPlan(val label: String, val defaultPrice: Double, val defaultDays: Int) {
    NONE("Free", 0.0, 0),
    STARTER("Starter", 100.0, 10),
    BASIC("Basic", 500.0, 90),
    PREMIUM("Premium", 799.0, 180),
    BUSINESS("Business", 999.0, 365)
}

enum class SubscriptionStatus(val label: String) {
    NONE("NONE"),
    ACTIVE("ACTIVE"),
    EXPIRED("EXPIRED"),
    RECHARGE_REQUIRED("RECHARGE_REQUIRED")
}

enum class PaymentProductType(val label: String) {
    SUBSCRIPTION("Subscription"),
    BOOST("Ad Boost"),
    FEATURED_PRODUCT("Featured Product"),
    FEATURED_BUSINESS("Featured Business"),
    FEATURED_SERVICE("Featured Service"),
    VERIFICATION("Business Verification"),
    PACKAGE("Business Package")
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CARD("Card"),
    NET_BANKING("Net Banking"),
    WALLET("Wallet")
}

enum class PaymentStatus(val label: String) {
    SUCCESSFUL("Successful"),
    PENDING("Pending"),
    FAILED("Failed"),
    REFUNDED("Refunded"),
    PARTIALLY_REFUNDED("Partially Refunded")
}

enum class RefundStatus(val label: String) {
    NONE("None"),
    REQUESTED("Requested"),
    REFUNDED("Refunded"),
    PARTIALLY_REFUNDED("Partially Refunded")
}

enum class VerificationStatus(val label: String) {
    PENDING_REVIEW("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

enum class WhatsAppDeliveryStatus(val label: String) {
    SENT("Sent"),
    DELIVERED("Delivered"),
    FAILED("Failed"),
    PENDING_CONFIG("Config Required")
}

enum class ComplaintStatus(val label: String) {
    OPEN("Open"),
    IN_REVIEW("In Review"),
    RESOLVED("Resolved"),
    DISMISSED("Dismissed")
}

enum class DateFilterPreset(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_30_DAYS("Last 30 Days"),
    THIS_MONTH("This Month"),
    PREVIOUS_MONTH("Previous Month"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time"),
    CUSTOM("Custom Date Range")
}

enum class AdminSection(val title: String) {
    DASHBOARD("Dashboard"),
    USER_MANAGEMENT("User Management"),
    PROFILE_ACTIVATION("Profile Activation"),
    SUSPENDED_PROFILES("Suspended Profiles"),
    DELETED_PROFILES("Deleted Profiles"),
    ADVERTISEMENT_MANAGEMENT("Advertisement Management"),
    PRODUCT_ADVERTISEMENTS("Product Advertisements"),
    BUSINESS_DIRECTORY("Business Directory"),
    SERVICE_ADVERTISEMENTS("Service Advertisements"),
    SUBSCRIPTION_MANAGEMENT("Subscription Management"),
    RECHARGE_MANAGEMENT("Recharge Management"),
    PAYMENT_TRANSACTIONS("Payment Transactions"),
    REVENUE_DASHBOARD("Revenue Dashboard"),
    FEATURED_ADVERTISEMENTS("Featured Advertisements"),
    BUSINESS_VERIFICATION("Business Verification"),
    WHATSAPP_NOTIFICATIONS("WhatsApp Notifications"),
    CATEGORY_MANAGEMENT("Category Management"),
    LOCATION_MANAGEMENT("Location Management"),
    CUSTOMER_COMPLAINTS("Customer Complaints"),
    REPORTS_ANALYTICS("Reports and Analytics"),
    ADMIN_ACTIVITY_LOGS("Admin Activity Logs"),
    WEBSITE_SETTINGS("Website Settings"),
    LOGOUT("Logout")
}

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val displayName: String = "",
    val email: String = "",
    val emailOtpVerified: Boolean = false,
    val mobileNumber: String = "",
    val mobileVerified: Boolean = false,
    val whatsappConsent: Boolean = false,
    val welcomeMessageSent: Boolean = false,
    val photoUrl: String? = null,
    val userType: String = UserType.INDIVIDUAL.name,
    val state: String = "",
    val district: String = "",
    val city: String = "",
    val locality: String = "",
    val businessName: String? = null,
    val businessAddress: String? = null,
    val businessVerified: Boolean = false,
    val profileStatus: String = ProfileStatus.ACTIVE.name,
    val subscriptionPlan: String = SubscriptionPlan.NONE.name,
    val subscriptionStatus: String = SubscriptionStatus.NONE.name,
    val subscriptionExpiryMillis: Long = 0L,
    val freeTrialUsed: Boolean = false,
    val freeTrialStartMillis: Long = 0L,
    val freeTrialExpiryMillis: Long = 0L,
    val lastTransactionId: String? = null,
    val suspensionReason: String? = null,
    val statusUpdatedBy: String? = null,
    val statusUpdatedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedUserType(): UserType = safeEnum(userType, UserType.INDIVIDUAL)
    fun resolvedProfileStatus(): ProfileStatus = safeEnum(profileStatus, ProfileStatus.ACTIVE)
    fun resolvedPlan(): SubscriptionPlan = safeEnum(subscriptionPlan, SubscriptionPlan.NONE)
    fun effectiveSubscriptionStatus(nowMillis: Long = System.currentTimeMillis()): SubscriptionStatus {
        val raw = safeEnum(subscriptionStatus, SubscriptionStatus.NONE)
        if (resolvedPlan() == SubscriptionPlan.NONE || raw == SubscriptionStatus.NONE) {
            return SubscriptionStatus.NONE
        }
        return if (subscriptionExpiryMillis > 0L && nowMillis > subscriptionExpiryMillis) {
            SubscriptionStatus.EXPIRED
        } else {
            raw
        }
    }

    /**
     * Profile phone numbers are revealed strictly to customers with an active paid plan
     * within their subscription validity period.
     */
    fun hasValidPaidMembership(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return resolvedPlan() != SubscriptionPlan.NONE &&
            effectiveSubscriptionStatus(nowMillis) == SubscriptionStatus.ACTIVE &&
            subscriptionExpiryMillis > nowMillis
    }

    fun isFreeTrialActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return !hasValidPaidMembership(nowMillis) &&
            freeTrialUsed &&
            freeTrialExpiryMillis > nowMillis
    }

    fun canStartFreeTrial(config: PlatformConfig, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return config.freeTrialEnabled &&
            !freeTrialUsed &&
            !hasValidPaidMembership(nowMillis)
    }

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "memberId" to memberId,
        "displayName" to displayName,
        "email" to email,
        "emailOtpVerified" to emailOtpVerified,
        "mobileNumber" to mobileNumber,
        "mobileVerified" to mobileVerified,
        "whatsappConsent" to whatsappConsent,
        "welcomeMessageSent" to welcomeMessageSent,
        "photoUrl" to photoUrl?.takeIf { it.isNotBlank() },
        "userType" to userType,
        "state" to state,
        "district" to district,
        "city" to city,
        "locality" to locality,
        "businessName" to businessName?.takeIf { it.isNotBlank() },
        "businessAddress" to businessAddress?.takeIf { it.isNotBlank() },
        "businessVerified" to false,
        "profileStatus" to ProfileStatus.ACTIVE.name,
        "subscriptionPlan" to SubscriptionPlan.NONE.name,
        "subscriptionStatus" to SubscriptionStatus.NONE.name,
        "subscriptionExpiryMillis" to 0L,
        "freeTrialUsed" to false,
        "freeTrialStartMillis" to 0L,
        "freeTrialExpiryMillis" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

fun maskPhoneNumberForDisplay(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    return if (digits.length >= 4) "••••••${digits.takeLast(2)} (Paid Only)" else "Hidden (Paid Only)"
}

@Keep
@IgnoreExtraProperties
data class Advertisement(
    @DocumentId val id: String = "",
    val sellerUid: String = "",
    val sellerMemberId: String = "",
    val sellerName: String = "",
    val sellerPhone: String = "",
    val modelType: String = AdModelType.PRODUCT.name,
    val condition: String = ProductCondition.NEW.name,
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val price: Double = 0.0,
    val priceLabel: String = "",
    val imageUri: String? = null,
    val state: String = "",
    val district: String = "",
    val city: String = "",
    val locality: String = "",
    val businessAddress: String? = null,
    val businessVerified: Boolean = false,
    val status: String = AdStatus.ACTIVE.name,
    val featured: Boolean = false,
    val boostPlan: String = BoostPlan.NONE.name,
    val boostExpiryMillis: Long = 0L,
    val rating: Double = 0.0,
    val reviewCount: Long = 0L,
    val suspensionReason: String? = null,
    val expiryMillis: Long = 0L,
    val isFreeTrialListing: Boolean = false,
    val validityDays: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedModelType(): AdModelType = safeEnum(modelType, AdModelType.PRODUCT)
    fun resolvedCondition(): ProductCondition = safeEnum(condition, ProductCondition.NA)
    fun resolvedStatus(nowMillis: Long = System.currentTimeMillis()): AdStatus {
        val raw = safeEnum(status, AdStatus.ACTIVE)
        return if (raw == AdStatus.ACTIVE && expiryMillis > 0L && nowMillis > expiryMillis) {
            AdStatus.EXPIRED
        } else {
            raw
        }
    }
    fun resolvedBoostPlan(): BoostPlan = safeEnum(boostPlan, BoostPlan.NONE)

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "sellerUid" to sellerUid,
        "sellerMemberId" to sellerMemberId,
        "sellerName" to sellerName,
        "sellerPhone" to sellerPhone,
        "modelType" to modelType,
        "condition" to condition,
        "title" to title,
        "description" to description,
        "category" to category,
        "price" to price,
        "priceLabel" to priceLabel,
        "imageUri" to imageUri?.takeIf { it.isNotBlank() },
        "state" to state,
        "district" to district,
        "city" to city,
        "locality" to locality,
        "businessAddress" to businessAddress?.takeIf { it.isNotBlank() },
        "businessVerified" to false,
        "status" to status,
        "featured" to false,
        "boostPlan" to BoostPlan.NONE.name,
        "boostExpiryMillis" to 0L,
        "rating" to 0.0,
        "reviewCount" to 0L,
        "expiryMillis" to expiryMillis,
        "isFreeTrialListing" to isFreeTrialListing,
        "validityDays" to validityDays,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val reviewerUid: String = "",
    val reviewerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val productType: String = PaymentProductType.SUBSCRIPTION.name,
    val planName: String = "",
    val amount: Double = 0.0,
    val gatewayCharges: Double = 0.0,
    val refundAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentGateway: String = "RAZORPAY",
    val gatewayReference: String = "",
    val paymentStatus: String = PaymentStatus.SUCCESSFUL.name,
    val refundStatus: String = RefundStatus.NONE.name,
    val state: String = "",
    val city: String = "",
    val targetAdId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedProductType(): PaymentProductType = safeEnum(productType, PaymentProductType.SUBSCRIPTION)
    fun resolvedPaymentMethod(): PaymentMethod = safeEnum(paymentMethod, PaymentMethod.UPI)
    fun resolvedPaymentStatus(): PaymentStatus = safeEnum(paymentStatus, PaymentStatus.PENDING)
    fun resolvedRefundStatus(): RefundStatus = safeEnum(refundStatus, RefundStatus.NONE)

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "memberId" to memberId,
        "memberName" to memberName,
        "productType" to productType,
        "planName" to planName,
        "amount" to amount,
        "gatewayCharges" to gatewayCharges,
        "refundAmount" to refundAmount,
        "paymentMethod" to paymentMethod,
        "paymentGateway" to paymentGateway,
        "gatewayReference" to gatewayReference,
        "paymentStatus" to paymentStatus,
        "refundStatus" to refundStatus,
        "state" to state,
        "city" to city,
        "targetAdId" to targetAdId?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val businessName: String = "",
    val documentType: String = "GST",
    val documentNumber: String = "",
    val documentNotes: String = "",
    val transactionId: String = "",
    val paymentVerified: Boolean = true,
    val status: String = VerificationStatus.PENDING_REVIEW.name,
    val reviewedBy: String? = null,
    val reviewNotes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): VerificationStatus = safeEnum(status, VerificationStatus.PENDING_REVIEW)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "memberId" to memberId,
        "businessName" to businessName,
        "documentType" to documentType,
        "documentNumber" to documentNumber,
        "documentNotes" to documentNotes,
        "transactionId" to transactionId,
        "paymentVerified" to paymentVerified,
        "status" to VerificationStatus.PENDING_REVIEW.name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class WhatsAppLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val userName: String = "",
    val mobileNumber: String = "",
    val cityState: String = "",
    val templateName: String = "dealfix_welcome",
    val messageBody: String = "",
    val senderNumber: String = "DEAL FIX Official Desk",
    val deliveryStatus: String = WhatsAppDeliveryStatus.PENDING_CONFIG.name,
    val gatewayMessageId: String? = null,
    val errorReason: String? = null,
    val retryCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedDeliveryStatus(): WhatsAppDeliveryStatus = safeEnum(deliveryStatus, WhatsAppDeliveryStatus.PENDING_CONFIG)

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "memberId" to memberId,
        "userName" to userName,
        "mobileNumber" to mobileNumber,
        "cityState" to cityState,
        "templateName" to templateName,
        "messageBody" to messageBody,
        "senderNumber" to senderNumber,
        "deliveryStatus" to deliveryStatus,
        "gatewayMessageId" to gatewayMessageId?.takeIf { it.isNotBlank() },
        "errorReason" to errorReason?.takeIf { it.isNotBlank() },
        "retryCount" to retryCount,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class MarketplaceCategory(
    @DocumentId val id: String = "",
    val modelType: String = AdModelType.PRODUCT.name,
    val name: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedModelType(): AdModelType = safeEnum(modelType, AdModelType.PRODUCT)
}

@Keep
@IgnoreExtraProperties
data class MarketplaceLocation(
    @DocumentId val id: String = "",
    val state: String = "",
    val district: String = "",
    val city: String = "",
    val locality: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerComplaint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val userName: String = "",
    val subject: String = "",
    val description: String = "",
    val relatedAdId: String? = null,
    val status: String = ComplaintStatus.OPEN.name,
    val adminReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): ComplaintStatus = safeEnum(status, ComplaintStatus.OPEN)

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "memberId" to memberId,
        "userName" to userName,
        "subject" to subject,
        "description" to description,
        "relatedAdId" to relatedAdId?.takeIf { it.isNotBlank() },
        "status" to ComplaintStatus.OPEN.name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class AdminActivityLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val adminEmail: String = "",
    val affectedId: String = "",
    val previousStatus: String = "",
    val newStatus: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "platform_settings",
    val brandName: String = "DEAL FIX",
    val brandLogoUri: String = "",
    val freeTrialEnabled: Boolean = true,
    val freeTrialDays: Long = 7L,
    val freeTrialMaxListings: Long = 3L,
    val autoWelcomeEnabled: Boolean = true,
    val whatsappTemplate: String = DEFAULT_WHATSAPP_TEMPLATE,
    val websiteUrl: String = "https://dealfix.in",
    val gatewayFeePercent: Double = 2.0,
    val starterPrice: Double = 100.0,
    val starterDays: Long = 10L,
    val basicPrice: Double = 500.0,
    val basicDays: Long = 90L,
    val premiumPrice: Double = 799.0,
    val premiumDays: Long = 180L,
    val businessPrice: Double = 999.0,
    val businessDays: Long = 365L,
    val boost3dPrice: Double = 99.0,
    val boost7dPrice: Double = 199.0,
    val boost15dPrice: Double = 349.0,
    val boost30dPrice: Double = 599.0,
    val featuredProductPrice: Double = 149.0,
    val featuredBusinessPrice: Double = 299.0,
    val featuredServicePrice: Double = 249.0,
    val verificationFeePrice: Double = 499.0,
    val leadPackagePrice: Double = 1499.0,
    val dealerPackagePrice: Double = 2499.0,
    val bulkPackagePrice: Double = 3999.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveBrandName(): String = brandName.trim().ifBlank { "DEAL FIX" }

    fun toWriteMap(): Map<String, Any> = mapOf(
        "brandName" to effectiveBrandName(),
        "brandLogoUri" to brandLogoUri.trim(),
        "freeTrialEnabled" to freeTrialEnabled,
        "freeTrialDays" to freeTrialDays.coerceIn(1L, 365L),
        "freeTrialMaxListings" to freeTrialMaxListings.coerceIn(1L, 100L),
        "autoWelcomeEnabled" to autoWelcomeEnabled,
        "whatsappTemplate" to whatsappTemplate,
        "websiteUrl" to websiteUrl,
        "gatewayFeePercent" to gatewayFeePercent,
        "starterPrice" to starterPrice,
        "starterDays" to starterDays,
        "basicPrice" to basicPrice,
        "basicDays" to basicDays,
        "premiumPrice" to premiumPrice,
        "premiumDays" to premiumDays,
        "businessPrice" to businessPrice,
        "businessDays" to businessDays,
        "boost3dPrice" to boost3dPrice,
        "boost7dPrice" to boost7dPrice,
        "boost15dPrice" to boost15dPrice,
        "boost30dPrice" to boost30dPrice,
        "featuredProductPrice" to featuredProductPrice,
        "featuredBusinessPrice" to featuredBusinessPrice,
        "featuredServicePrice" to featuredServicePrice,
        "verificationFeePrice" to verificationFeePrice,
        "leadPackagePrice" to leadPackagePrice,
        "dealerPackagePrice" to dealerPackagePrice,
        "bulkPackagePrice" to bulkPackagePrice,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        const val DEFAULT_WHATSAPP_TEMPLATE =
            """Hello [USER NAME],

Welcome to DEAL FIX!

Your registration has been completed successfully.

Your Member ID: [MEMBER ID]

Your Name: [USER NAME]

Your Location: [CITY, STATE]

You can now explore our marketplace to:

- Buy and Sell Products.
- Register Your Business.
- Advertise Your Services.
- Find Local Shops.
- Find Electricians, Plumbers and Technicians.
- Connect with Customers Across India.

Please complete your profile and select a membership plan to activate the applicable advertising and business features.

Visit DEAL FIX: [WEBSITE URL]

Thank you for joining us!

DEAL FIX
Buy | Sell | Services | Businesses."""
    }
}
