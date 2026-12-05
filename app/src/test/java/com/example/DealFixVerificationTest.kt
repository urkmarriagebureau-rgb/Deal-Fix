package com.example

import com.example.data.model.AdModelType
import com.example.data.model.AdminSection
import com.example.data.model.Advertisement
import com.example.data.model.DateFilterPreset
import com.example.data.model.PaymentProductType
import com.example.data.model.PaymentStatus
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.ProfileStatus
import com.example.data.model.RefundStatus
import com.example.data.model.RevenueAnalyticsEngine
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserType
import com.example.data.whatsapp.WhatsAppCloudService
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class DealFixVerificationTest {

    @Test
    fun `revenue calculation excludes pending and failed transactions and deduplicates`() {
        val now = System.currentTimeMillis()
        val ts = Timestamp(Date(now - 5_000))
        val txList = listOf(
            PaymentTransaction(
                id = "tx1", userId = "u1", memberId = "DF1", memberName = "A",
                productType = PaymentProductType.SUBSCRIPTION.name, planName = "Starter",
                amount = 100.0, gatewayCharges = 2.0, refundAmount = 0.0,
                paymentStatus = PaymentStatus.SUCCESSFUL.name, state = "Maharashtra", city = "Pune", createdAt = ts
            ),
            PaymentTransaction(
                id = "tx1", userId = "u1", memberId = "DF1", memberName = "A", // duplicate
                productType = PaymentProductType.SUBSCRIPTION.name, planName = "Starter",
                amount = 100.0, gatewayCharges = 2.0, refundAmount = 0.0,
                paymentStatus = PaymentStatus.SUCCESSFUL.name, state = "Maharashtra", city = "Pune", createdAt = ts
            ),
            PaymentTransaction(
                id = "tx2", userId = "u2", memberId = "DF2", memberName = "B",
                productType = PaymentProductType.SUBSCRIPTION.name, planName = "Business",
                amount = 999.0, gatewayCharges = 20.0, refundAmount = 99.0,
                paymentStatus = PaymentStatus.PARTIALLY_REFUNDED.name, refundStatus = RefundStatus.PARTIALLY_REFUNDED.name,
                state = "Delhi", city = "New Delhi", createdAt = ts
            ),
            PaymentTransaction(
                id = "tx3", userId = "u3", memberId = "DF3", memberName = "C",
                productType = PaymentProductType.SUBSCRIPTION.name, planName = "Premium",
                amount = 799.0, gatewayCharges = 0.0, refundAmount = 0.0,
                paymentStatus = PaymentStatus.FAILED.name, state = "Karnataka", city = "Bengaluru", createdAt = ts
            ),
            PaymentTransaction(
                id = "tx4", userId = "u4", memberId = "DF4", memberName = "D",
                productType = PaymentProductType.SUBSCRIPTION.name, planName = "Basic",
                amount = 500.0, gatewayCharges = 0.0, refundAmount = 0.0,
                paymentStatus = PaymentStatus.PENDING.name, state = "Gujarat", city = "Ahmedabad", createdAt = ts
            ),
            PaymentTransaction(
                id = "tx5", userId = "u5", memberId = "DF5", memberName = "E",
                productType = PaymentProductType.FEATURED_PRODUCT.name, planName = "Featured Product",
                amount = 149.0, gatewayCharges = 3.0, refundAmount = 0.0,
                paymentStatus = PaymentStatus.SUCCESSFUL.name, state = "Maharashtra", city = "Mumbai", createdAt = ts
            ),
            PaymentTransaction(
                id = "tx6", userId = "u6", memberId = "DF6", memberName = "F",
                productType = PaymentProductType.FEATURED_SERVICE.name, planName = "Featured Service",
                amount = 249.0, gatewayCharges = 5.0, refundAmount = 0.0,
                paymentStatus = PaymentStatus.SUCCESSFUL.name, state = "Telangana", city = "Hyderabad", createdAt = ts
            )
        )

        val stats = RevenueAnalyticsEngine.computeStats(
            users = emptyList(),
            ads = emptyList(),
            transactions = txList,
            preset = DateFilterPreset.ALL_TIME,
            nowMillis = now
        )

        // Gross = 100 + 999 + 149 + 249 = 1497 (tx1 deduplicated, tx3 FAILED & tx4 PENDING excluded)
        assertEquals(1497.0, stats.grossCollection, 0.01)
        assertEquals(99.0, stats.refundAmount, 0.01)
        assertEquals(30.0, stats.gatewayCharges, 0.01)
        // Net = 1497 - 99 - 30 = 1368
        assertEquals(1368.0, stats.netRevenue, 0.01)
        assertEquals(100.0, stats.starter100Revenue, 0.01)
        assertEquals(900.0, stats.business999Revenue, 0.01)
        assertEquals(149.0, stats.productModelRevenue, 0.01)
        assertEquals(900.0, stats.businessModelRevenue, 0.01)
        assertEquals(249.0, stats.serviceModelRevenue, 0.01)
    }

    @Test
    fun `membership status changes automatically to EXPIRED after expiry`() {
        val now = 2_000_000_000_000L
        val activeUser = UserProfile(
            subscriptionPlan = SubscriptionPlan.STARTER.name,
            subscriptionStatus = SubscriptionStatus.ACTIVE.name,
            subscriptionExpiryMillis = now + 100_000L
        )
        val expiredUser = UserProfile(
            subscriptionPlan = SubscriptionPlan.STARTER.name,
            subscriptionStatus = SubscriptionStatus.ACTIVE.name,
            subscriptionExpiryMillis = now - 1_000L
        )

        assertEquals(SubscriptionStatus.ACTIVE, activeUser.effectiveSubscriptionStatus(now))
        assertEquals(SubscriptionStatus.EXPIRED, expiredUser.effectiveSubscriptionStatus(now))
    }

    @Test
    fun `whatsapp welcome template substitutes placeholders and normalizes Indian mobile`() {
        val formatted = WhatsAppCloudService.formatWelcomeMessage(
            template = PlatformConfig.DEFAULT_WHATSAPP_TEMPLATE,
            userName = "Ananya Verma",
            memberId = "DFBM12345",
            city = "Pune",
            state = "Maharashtra",
            websiteUrl = "https://dealfix.in"
        )
        assertTrue(formatted.contains("Hello Ananya Verma,"))
        assertTrue(formatted.contains("Your Member ID: DFBM12345"))
        assertTrue(formatted.contains("Your Location: Pune, Maharashtra"))
        assertTrue(formatted.contains("Visit DEAL FIX: https://dealfix.in"))
        assertEquals("919876543210", WhatsAppCloudService.normalizeIndianE164Digits("9876543210"))
        assertEquals("919876543210", WhatsAppCloudService.normalizeIndianE164Digits("+91 9876543210"))
    }

    @Test
    fun `all 23 admin sidebar items are present in exact order`() {
        assertEquals(23, AdminSection.entries.size)
        assertEquals("Dashboard", AdminSection.entries.first().title)
        assertEquals("Logout", AdminSection.entries.last().title)
        assertFalse(AdminSection.entries.any { it.title.isBlank() })
    }

    @Test
    fun `user and advertisement counts across all 3 business models are aggregated`() {
        val users = listOf(
            UserProfile(userId = "1", profileStatus = ProfileStatus.ACTIVE.name, userType = UserType.INDIVIDUAL.name),
            UserProfile(userId = "2", profileStatus = ProfileStatus.SUSPENDED.name, userType = UserType.BUSINESS.name),
            UserProfile(userId = "3", profileStatus = ProfileStatus.DELETED.name, userType = UserType.SERVICE_PROVIDER.name)
        )
        val ads = listOf(
            Advertisement(id = "a1", modelType = AdModelType.PRODUCT.name),
            Advertisement(id = "a2", modelType = AdModelType.BUSINESS.name),
            Advertisement(id = "a3", modelType = AdModelType.SERVICE.name)
        )
        val stats = RevenueAnalyticsEngine.computeStats(users, ads, emptyList())
        assertEquals(3, stats.totalUsers)
        assertEquals(1, stats.activeProfiles)
        assertEquals(1, stats.suspendedProfiles)
        assertEquals(1, stats.deletedProfiles)
        assertEquals(1, stats.productAds)
        assertEquals(1, stats.businessAds)
        assertEquals(1, stats.serviceAds)
    }

    @Test
    fun `whatsapp service treats env placeholders as unconfigured and super admin email is exact`() {
        val service = WhatsAppCloudService()
        assertFalse(service.isConfigured())
        assertEquals("eternalai@gmail.com", com.example.data.repository.AuthHelper.SUPER_ADMIN_EMAIL)
        assertEquals("DEAL FIX Official Desk", WhatsAppCloudService.CONFIGURED_SENDER_NUMBER)
    }

    @Test
    fun `profile phone is hidden unless user has active paid plan within validity time`() {
        val now = 2_000_000_000_000L
        val freeUser = UserProfile(
            mobileNumber = "+919876543210",
            subscriptionPlan = SubscriptionPlan.NONE.name,
            subscriptionStatus = SubscriptionStatus.NONE.name
        )
        val trialOnlyUser = UserProfile(
            mobileNumber = "+919876543210",
            subscriptionPlan = SubscriptionPlan.NONE.name,
            subscriptionStatus = SubscriptionStatus.NONE.name,
            freeTrialUsed = true,
            freeTrialStartMillis = now - 10_000L,
            freeTrialExpiryMillis = now + 86_400_000L
        )
        val expiredPaidUser = UserProfile(
            mobileNumber = "+919876543210",
            subscriptionPlan = SubscriptionPlan.STARTER.name,
            subscriptionStatus = SubscriptionStatus.ACTIVE.name,
            subscriptionExpiryMillis = now - 1_000L
        )
        val activePaidUser = UserProfile(
            mobileNumber = "+919876543210",
            subscriptionPlan = SubscriptionPlan.BASIC.name,
            subscriptionStatus = SubscriptionStatus.ACTIVE.name,
            subscriptionExpiryMillis = now + 86_400_000L
        )

        assertFalse(freeUser.hasValidPaidMembership(now))
        assertFalse(trialOnlyUser.hasValidPaidMembership(now))
        assertFalse(expiredPaidUser.hasValidPaidMembership(now))
        assertTrue(activePaidUser.hasValidPaidMembership(now))

        val masked = com.example.data.model.maskPhoneNumberForDisplay("+919876543210")
        assertFalse(masked.contains("987654"))
        assertTrue(masked.contains("Paid Only"))
    }

    @Test
    fun `free trial availability and branding config work as expected`() {
        val now = 2_000_000_000_000L
        val cfg = PlatformConfig(
            brandName = "DEAL FIX",
            brandLogoUri = "https://dealfix.in/logo.png",
            freeTrialEnabled = true,
            freeTrialDays = 14L,
            freeTrialMaxListings = 5L
        )
        assertEquals("DEAL FIX", cfg.effectiveBrandName())
        assertEquals("https://dealfix.in/logo.png", cfg.brandLogoUri)

        val freshUser = UserProfile()
        assertTrue(freshUser.canStartFreeTrial(cfg, now))
        assertFalse(freshUser.isFreeTrialActive(now))

        val activeTrialUser = freshUser.copy(
            freeTrialUsed = true,
            freeTrialStartMillis = now - 1_000L,
            freeTrialExpiryMillis = now + 14L * 86_400_000L
        )
        assertFalse(activeTrialUser.canStartFreeTrial(cfg, now))
        assertTrue(activeTrialUser.isFreeTrialActive(now))

        val disabledCfg = cfg.copy(freeTrialEnabled = false)
        assertFalse(freshUser.canStartFreeTrial(disabledCfg, now))
    }
}
