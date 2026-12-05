package com.example.data.model

import java.util.Calendar

data class AdminDashboardStats(
    // User stats
    val totalUsers: Int = 0,
    val activeProfiles: Int = 0,
    val suspendedProfiles: Int = 0,
    val deletedProfiles: Int = 0,
    val inactiveProfiles: Int = 0,
    val newRegistrationsToday: Int = 0,
    val registrationsThisMonth: Int = 0,
    val individualMembers: Int = 0,
    val businessMembers: Int = 0,
    val serviceProviders: Int = 0,
    // Ad stats
    val totalAds: Int = 0,
    val activeAds: Int = 0,
    val suspendedAds: Int = 0,
    val deletedAds: Int = 0,
    val pendingAds: Int = 0,
    val expiredAds: Int = 0,
    val productAds: Int = 0,
    val businessAds: Int = 0,
    val serviceAds: Int = 0,
    // Subscription stats
    val activeSubscriptions: Int = 0,
    val expiredSubscriptions: Int = 0,
    val rechargeRequired: Int = 0,
    val newMembershipPurchases: Int = 0,
    val renewals: Int = 0,
    val planWiseCounts: Map<SubscriptionPlan, Int> = emptyMap(),
    // Revenue stats (filtered & all-time)
    val grossCollection: Double = 0.0,
    val totalRevenue: Double = 0.0,
    val todayRevenue: Double = 0.0,
    val weekRevenue: Double = 0.0,
    val monthRevenue: Double = 0.0,
    val yearRevenue: Double = 0.0,
    val starter100Revenue: Double = 0.0,
    val basic500Revenue: Double = 0.0,
    val premium799Revenue: Double = 0.0,
    val business999Revenue: Double = 0.0,
    val starter100Count: Int = 0,
    val basic500Count: Int = 0,
    val premium799Count: Int = 0,
    val business999Count: Int = 0,
    val boostRevenue: Double = 0.0,
    val featuredRevenue: Double = 0.0,
    val verificationRevenue: Double = 0.0,
    val productModelRevenue: Double = 0.0,
    val businessModelRevenue: Double = 0.0,
    val serviceModelRevenue: Double = 0.0,
    val refundAmount: Double = 0.0,
    val gatewayCharges: Double = 0.0,
    val netRevenue: Double = 0.0,
    // Graphical series
    val monthlyRevenueSeries: List<Pair<String, Double>> = emptyList(),
    val dailyRegistrationSeries: List<Pair<String, Int>> = emptyList(),
    val stateWiseRevenue: List<Pair<String, Double>> = emptyList(),
    val cityWiseRevenue: List<Pair<String, Double>> = emptyList(),
    val paymentSuccessCount: Int = 0,
    val paymentFailedCount: Int = 0,
    val paymentPendingCount: Int = 0
)

object RevenueAnalyticsEngine {

    fun dateRangeMillis(
        preset: DateFilterPreset,
        customStartMillis: Long? = null,
        customEndMillis: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        fun startOfDay(c: Calendar): Long {
            val copy = c.clone() as Calendar
            copy.set(Calendar.HOUR_OF_DAY, 0)
            copy.set(Calendar.MINUTE, 0)
            copy.set(Calendar.SECOND, 0)
            copy.set(Calendar.MILLISECOND, 0)
            return copy.timeInMillis
        }

        val todayStart = startOfDay(cal)
        return when (preset) {
            DateFilterPreset.TODAY -> todayStart to nowMillis
            DateFilterPreset.YESTERDAY -> {
                val y = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                val yStart = startOfDay(y)
                yStart to (todayStart - 1L)
            }
            DateFilterPreset.LAST_7_DAYS -> (todayStart - 6L * 86400000L) to nowMillis
            DateFilterPreset.LAST_30_DAYS -> (todayStart - 29L * 86400000L) to nowMillis
            DateFilterPreset.THIS_MONTH -> {
                val m = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                startOfDay(m) to nowMillis
            }
            DateFilterPreset.PREVIOUS_MONTH -> {
                val thisMonthStart = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                val prevMonthStart = (thisMonthStart.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                startOfDay(prevMonthStart) to (startOfDay(thisMonthStart) - 1L)
            }
            DateFilterPreset.THIS_YEAR -> {
                val yr = (cal.clone() as Calendar).apply {
                    set(Calendar.MONTH, Calendar.JANUARY)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                startOfDay(yr) to nowMillis
            }
            DateFilterPreset.ALL_TIME -> 0L to Long.MAX_VALUE
            DateFilterPreset.CUSTOM -> (customStartMillis ?: 0L) to (customEndMillis ?: nowMillis)
        }
    }

    fun computeStats(
        users: List<UserProfile>,
        ads: List<Advertisement>,
        transactions: List<PaymentTransaction>,
        preset: DateFilterPreset = DateFilterPreset.ALL_TIME,
        customStartMillis: Long? = null,
        customEndMillis: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): AdminDashboardStats {
        val (rangeStart, rangeEnd) = dateRangeMillis(preset, customStartMillis, customEndMillis, nowMillis)
        val (todayStart, _) = dateRangeMillis(DateFilterPreset.TODAY, nowMillis = nowMillis)
        val (weekStart, _) = dateRangeMillis(DateFilterPreset.LAST_7_DAYS, nowMillis = nowMillis)
        val (monthStart, _) = dateRangeMillis(DateFilterPreset.THIS_MONTH, nowMillis = nowMillis)
        val (yearStart, _) = dateRangeMillis(DateFilterPreset.THIS_YEAR, nowMillis = nowMillis)

        // Deduplicate transactions by id / gatewayReference so same payment is never counted twice
        val dedupTx = transactions
            .distinctBy { if (it.id.isNotBlank()) it.id else it.gatewayReference }

        fun txTime(tx: PaymentTransaction): Long = tx.createdAt?.toDate()?.time ?: nowMillis
        fun userTime(u: UserProfile): Long = u.createdAt?.toDate()?.time ?: nowMillis

        val filteredTx = dedupTx.filter {
            val t = txTime(it)
            t in rangeStart..rangeEnd
        }

        // Only count SUCCESSFUL, REFUNDED, PARTIALLY_REFUNDED for verified revenue/refunds; exclude PENDING and FAILED
        fun isVerifiedPaid(tx: PaymentTransaction): Boolean {
            val st = tx.resolvedPaymentStatus()
            return st == PaymentStatus.SUCCESSFUL || st == PaymentStatus.REFUNDED || st == PaymentStatus.PARTIALLY_REFUNDED
        }

        val allVerifiedPaid = dedupTx.filter(::isVerifiedPaid)
        val filteredVerifiedPaid = filteredTx.filter(::isVerifiedPaid)

        // Strict exclusion: Pending & Failed NEVER counted as revenue
        val grossCollection = filteredVerifiedPaid.sumOf { it.amount }
        val refunds = filteredVerifiedPaid.sumOf { it.refundAmount }
        val gatewayCharges = filteredVerifiedPaid.sumOf { it.gatewayCharges }
        val netRevenue = grossCollection - refunds - gatewayCharges

        val totalRevenueAll = allVerifiedPaid.sumOf { it.amount - it.refundAmount }
        val todayRev = allVerifiedPaid.filter { txTime(it) >= todayStart }.sumOf { it.amount - it.refundAmount }
        val weekRev = allVerifiedPaid.filter { txTime(it) >= weekStart }.sumOf { it.amount - it.refundAmount }
        val monthRev = allVerifiedPaid.filter { txTime(it) >= monthStart }.sumOf { it.amount - it.refundAmount }
        val yearRev = allVerifiedPaid.filter { txTime(it) >= yearStart }.sumOf { it.amount - it.refundAmount }

        val starterTx = filteredVerifiedPaid.filter {
            it.resolvedProductType() == PaymentProductType.SUBSCRIPTION &&
                it.planName.contains("Starter", ignoreCase = true)
        }
        val basicTx = filteredVerifiedPaid.filter {
            it.resolvedProductType() == PaymentProductType.SUBSCRIPTION &&
                it.planName.contains("Basic", ignoreCase = true)
        }
        val premiumTx = filteredVerifiedPaid.filter {
            it.resolvedProductType() == PaymentProductType.SUBSCRIPTION &&
                it.planName.contains("Premium", ignoreCase = true)
        }
        val businessTx = filteredVerifiedPaid.filter {
            it.resolvedProductType() == PaymentProductType.SUBSCRIPTION &&
                it.planName.contains("Business", ignoreCase = true)
        }

        val boostRev = filteredVerifiedPaid
            .filter { it.resolvedProductType() == PaymentProductType.BOOST }
            .sumOf { it.amount - it.refundAmount }
        val featuredRev = filteredVerifiedPaid
            .filter {
                it.resolvedProductType() in setOf(
                    PaymentProductType.FEATURED_PRODUCT,
                    PaymentProductType.FEATURED_BUSINESS,
                    PaymentProductType.FEATURED_SERVICE
                )
            }
            .sumOf { it.amount - it.refundAmount }
        val verificationRev = filteredVerifiedPaid
            .filter { it.resolvedProductType() == PaymentProductType.VERIFICATION }
            .sumOf { it.amount - it.refundAmount }

        val productModelRev = filteredVerifiedPaid
            .filter { it.resolvedProductType() == PaymentProductType.FEATURED_PRODUCT }
            .sumOf { it.amount - it.refundAmount }
        val businessModelRev = filteredVerifiedPaid
            .filter {
                it.resolvedProductType() == PaymentProductType.FEATURED_BUSINESS ||
                    it.resolvedProductType() == PaymentProductType.VERIFICATION ||
                    (it.resolvedProductType() == PaymentProductType.SUBSCRIPTION &&
                        it.planName.contains("Business", ignoreCase = true))
            }
            .sumOf { it.amount - it.refundAmount }
        val serviceModelRev = filteredVerifiedPaid
            .filter { it.resolvedProductType() == PaymentProductType.FEATURED_SERVICE }
            .sumOf { it.amount - it.refundAmount }

        val activeUsers = users.count { it.resolvedProfileStatus() == ProfileStatus.ACTIVE }
        val suspendedUsers = users.count { it.resolvedProfileStatus() == ProfileStatus.SUSPENDED }
        val deletedUsers = users.count { it.resolvedProfileStatus() == ProfileStatus.DELETED }
        val inactiveUsers = users.count { it.resolvedProfileStatus() == ProfileStatus.INACTIVE }

        val activeSubs = users.count { it.effectiveSubscriptionStatus(nowMillis) == SubscriptionStatus.ACTIVE }
        val expiredSubs = users.count { it.effectiveSubscriptionStatus(nowMillis) == SubscriptionStatus.EXPIRED }
        val rechargeRequired = users.count {
            val eff = it.effectiveSubscriptionStatus(nowMillis)
            eff == SubscriptionStatus.EXPIRED || eff == SubscriptionStatus.RECHARGE_REQUIRED
        }

        val subUsersTx = filteredVerifiedPaid.filter { it.resolvedProductType() == PaymentProductType.SUBSCRIPTION }
        val userPurchaseCounts = subUsersTx.groupingBy { it.userId }.eachCount()
        val newPurchases = userPurchaseCounts.values.count { it >= 1 }
        val renewals = subUsersTx.size - newPurchases

        val planCounts = SubscriptionPlan.entries
            .filter { it != SubscriptionPlan.NONE }
            .associateWith { plan ->
                users.count {
                    it.resolvedPlan() == plan &&
                        it.effectiveSubscriptionStatus(nowMillis) == SubscriptionStatus.ACTIVE
                }
            }

        val monthLabels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val monthlyGrouped = allVerifiedPaid.groupBy { tx ->
            val c = Calendar.getInstance().apply { timeInMillis = txTime(tx) }
            monthLabels[c.get(Calendar.MONTH)]
        }
        val monthlySeries = monthLabels.map { m ->
            m to (monthlyGrouped[m]?.sumOf { it.amount - it.refundAmount } ?: 0.0)
        }.filter { it.second > 0.0 }.ifEmpty {
            val currMonth = monthLabels[Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.MONTH)]
            listOf(currMonth to totalRevenueAll)
        }

        val dayFormat = java.text.SimpleDateFormat("dd MMM", java.util.Locale.ENGLISH)
        val dailyRegs = (0..6).reversed().map { daysAgo ->
            val start = todayStart - daysAgo * 86400000L
            val end = start + 86400000L - 1L
            val label = dayFormat.format(java.util.Date(start))
            val cnt = users.count { userTime(it) in start..end }
            label to cnt
        }

        val stateRev = filteredVerifiedPaid
            .filter { it.state.isNotBlank() }
            .groupBy { it.state }
            .map { (state, list) -> state to list.sumOf { it.amount - it.refundAmount } }
            .sortedByDescending { it.second }
            .take(8)

        val cityRev = filteredVerifiedPaid
            .filter { it.city.isNotBlank() }
            .groupBy { it.city }
            .map { (city, list) -> city to list.sumOf { it.amount - it.refundAmount } }
            .sortedByDescending { it.second }
            .take(8)

        return AdminDashboardStats(
            totalUsers = users.size,
            activeProfiles = activeUsers,
            suspendedProfiles = suspendedUsers,
            deletedProfiles = deletedUsers,
            inactiveProfiles = inactiveUsers,
            newRegistrationsToday = users.count { userTime(it) >= todayStart },
            registrationsThisMonth = users.count { userTime(it) >= monthStart },
            individualMembers = users.count { it.resolvedUserType() == UserType.INDIVIDUAL },
            businessMembers = users.count { it.resolvedUserType() == UserType.BUSINESS },
            serviceProviders = users.count { it.resolvedUserType() == UserType.SERVICE_PROVIDER },
            totalAds = ads.size,
            activeAds = ads.count { it.resolvedStatus(nowMillis) == AdStatus.ACTIVE },
            suspendedAds = ads.count { it.resolvedStatus(nowMillis) == AdStatus.SUSPENDED },
            deletedAds = ads.count { it.resolvedStatus(nowMillis) == AdStatus.DELETED },
            pendingAds = ads.count { it.resolvedStatus(nowMillis) == AdStatus.PENDING },
            expiredAds = ads.count { it.resolvedStatus(nowMillis) == AdStatus.EXPIRED },
            productAds = ads.count { it.resolvedModelType() == AdModelType.PRODUCT },
            businessAds = ads.count { it.resolvedModelType() == AdModelType.BUSINESS },
            serviceAds = ads.count { it.resolvedModelType() == AdModelType.SERVICE },
            activeSubscriptions = activeSubs,
            expiredSubscriptions = expiredSubs,
            rechargeRequired = rechargeRequired,
            newMembershipPurchases = newPurchases,
            renewals = renewals.coerceAtLeast(0),
            planWiseCounts = planCounts,
            grossCollection = grossCollection,
            totalRevenue = totalRevenueAll,
            todayRevenue = todayRev,
            weekRevenue = weekRev,
            monthRevenue = monthRev,
            yearRevenue = yearRev,
            starter100Revenue = starterTx.sumOf { it.amount - it.refundAmount },
            basic500Revenue = basicTx.sumOf { it.amount - it.refundAmount },
            premium799Revenue = premiumTx.sumOf { it.amount - it.refundAmount },
            business999Revenue = businessTx.sumOf { it.amount - it.refundAmount },
            starter100Count = starterTx.size,
            basic500Count = basicTx.size,
            premium799Count = premiumTx.size,
            business999Count = businessTx.size,
            boostRevenue = boostRev,
            featuredRevenue = featuredRev,
            verificationRevenue = verificationRev,
            productModelRevenue = productModelRev,
            businessModelRevenue = businessModelRev,
            serviceModelRevenue = serviceModelRev,
            refundAmount = refunds,
            gatewayCharges = gatewayCharges,
            netRevenue = netRevenue,
            monthlyRevenueSeries = monthlySeries,
            dailyRegistrationSeries = dailyRegs,
            stateWiseRevenue = stateRev,
            cityWiseRevenue = cityRev,
            paymentSuccessCount = filteredTx.count { it.resolvedPaymentStatus() == PaymentStatus.SUCCESSFUL },
            paymentFailedCount = filteredTx.count { it.resolvedPaymentStatus() == PaymentStatus.FAILED },
            paymentPendingCount = filteredTx.count { it.resolvedPaymentStatus() == PaymentStatus.PENDING }
        )
    }
}
