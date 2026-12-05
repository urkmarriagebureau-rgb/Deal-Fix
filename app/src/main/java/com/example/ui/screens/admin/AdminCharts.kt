package com.example.ui.screens.admin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.export.ExportFormat
import com.example.data.model.AdminDashboardStats
import com.example.data.model.DateFilterPreset
import com.example.data.model.SubscriptionPlan
import com.example.ui.theme.BharatGold
import com.example.ui.theme.BharatSaffron
import com.example.ui.theme.BharatTeal
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusDeletedRed
import com.example.ui.theme.StatusInactiveGrey
import com.example.ui.theme.StatusSuspendedOrange
import com.example.ui.theme.VerifiedBlue

@Composable
fun AdminDashboardOverviewSection(
    stats: AdminDashboardStats,
    selectedPreset: DateFilterPreset,
    onSelectPreset: (DateFilterPreset) -> Unit,
    onExport: (ExportFormat) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Super Admin Dashboard", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
                    Text("Live India Marketplace Analytics & Financial Summary", style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        OutlinedButton(onClick = { onExport(fmt) }) {
                            Text(fmt.label)
                        }
                    }
                }
            }
        }

        // Date Filters
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateFilterPreset.entries.filter { it != DateFilterPreset.CUSTOM }.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.label) }
                    )
                }
            }
        }

        // 1. User Management KPIs
        item {
            KpiSectionCard(
                title = "User Management",
                items = listOf(
                    "Total Users" to "${stats.totalUsers}",
                    "Active" to "${stats.activeProfiles}",
                    "Suspended" to "${stats.suspendedProfiles}",
                    "Deleted" to "${stats.deletedProfiles}",
                    "New Today" to "${stats.newRegistrationsToday}",
                    "This Month" to "${stats.registrationsThisMonth}",
                    "Individuals" to "${stats.individualMembers}",
                    "Businesses" to "${stats.businessMembers}",
                    "Service Pros" to "${stats.serviceProviders}"
                )
            )
        }

        // 2. Advertisement Management KPIs
        item {
            KpiSectionCard(
                title = "Advertisement Management",
                items = listOf(
                    "Total Ads" to "${stats.totalAds}",
                    "Active Ads" to "${stats.activeAds}",
                    "Suspended" to "${stats.suspendedAds}",
                    "Deleted" to "${stats.deletedAds}",
                    "Pending" to "${stats.pendingAds}",
                    "Expired" to "${stats.expiredAds}",
                    "Product Ads" to "${stats.productAds}",
                    "Business Ads" to "${stats.businessAds}",
                    "Service Ads" to "${stats.serviceAds}"
                )
            )
        }

        // 3. Subscription Management KPIs
        item {
            KpiSectionCard(
                title = "Subscription Management",
                items = listOf(
                    "Active Subs" to "${stats.activeSubscriptions}",
                    "Expired Subs" to "${stats.expiredSubscriptions}",
                    "Recharge Req" to "${stats.rechargeRequired}",
                    "New Purchases" to "${stats.newMembershipPurchases}",
                    "Renewals" to "${stats.renewals}",
                    "Starter (₹100)" to "${stats.planWiseCounts[SubscriptionPlan.STARTER] ?: 0}",
                    "Basic (₹500)" to "${stats.planWiseCounts[SubscriptionPlan.BASIC] ?: 0}",
                    "Premium (₹799)" to "${stats.planWiseCounts[SubscriptionPlan.PREMIUM] ?: 0}",
                    "Business (₹999)" to "${stats.planWiseCounts[SubscriptionPlan.BUSINESS] ?: 0}"
                )
            )
        }

        // 4. Revenue Management KPIs
        item {
            KpiSectionCard(
                title = "Revenue Management (${selectedPreset.label})",
                items = listOf(
                    "Total Revenue" to "₹${stats.totalRevenue.toInt()}",
                    "Today" to "₹${stats.todayRevenue.toInt()}",
                    "This Week" to "₹${stats.weekRevenue.toInt()}",
                    "This Month" to "₹${stats.monthRevenue.toInt()}",
                    "This Year" to "₹${stats.yearRevenue.toInt()}",
                    "₹100 Plan" to "₹${stats.starter100Revenue.toInt()}",
                    "₹500 Plan" to "₹${stats.basic500Revenue.toInt()}",
                    "₹799 Plan" to "₹${stats.premium799Revenue.toInt()}",
                    "₹999 Plan" to "₹${stats.business999Revenue.toInt()}",
                    "Ad Boosts" to "₹${stats.boostRevenue.toInt()}",
                    "Featured" to "₹${stats.featuredRevenue.toInt()}",
                    "Refunds" to "₹${stats.refundAmount.toInt()}",
                    "Gateway Fees" to "₹${stats.gatewayCharges.toInt()}",
                    "Net Revenue" to "₹${stats.netRevenue.toInt()}"
                )
            )
        }

        // Graphical Reports
        item {
            BarChartCard(
                title = "Monthly Revenue Chart (₹)",
                entries = stats.monthlyRevenueSeries,
                barColor = BharatTeal
            )
        }
        item {
            BarChartCard(
                title = "Daily Registrations (Last 7 Days)",
                entries = stats.dailyRegistrationSeries.map { it.first to it.second.toDouble() },
                barColor = BharatSaffron,
                integerValues = true
            )
        }
        item {
            BarChartCard(
                title = "Membership Plan Comparison (₹ Revenue)",
                entries = listOf(
                    "Starter" to stats.starter100Revenue,
                    "Basic" to stats.basic500Revenue,
                    "Premium" to stats.premium799Revenue,
                    "Business" to stats.business999Revenue
                ),
                barColor = BharatGold
            )
        }
        item {
            DonutChartCard(
                title = "Active vs Inactive / Suspended Profiles",
                slices = listOf(
                    Triple("Active", stats.activeProfiles.toFloat(), StatusActiveGreen),
                    Triple("Suspended", stats.suspendedProfiles.toFloat(), StatusSuspendedOrange),
                    Triple("Inactive", stats.inactiveProfiles.toFloat(), StatusInactiveGrey),
                    Triple("Deleted", stats.deletedProfiles.toFloat(), StatusDeletedRed)
                )
            )
        }
        item {
            DonutChartCard(
                title = "Product vs Business vs Service Advertisements",
                slices = listOf(
                    Triple("Products", stats.productAds.toFloat(), BharatTeal),
                    Triple("Businesses", stats.businessAds.toFloat(), VerifiedBlue),
                    Triple("Services", stats.serviceAds.toFloat(), BharatSaffron)
                )
            )
        }
        item {
            HorizontalRankChartCard(
                title = "State-wise Revenue (₹)",
                entries = stats.stateWiseRevenue,
                barColor = BharatTeal
            )
        }
        item {
            HorizontalRankChartCard(
                title = "City-wise Revenue (₹)",
                entries = stats.cityWiseRevenue,
                barColor = BharatSaffron
            )
        }
        item {
            DonutChartCard(
                title = "Payment Success vs Failure Statistics",
                slices = listOf(
                    Triple("Successful", stats.paymentSuccessCount.toFloat(), StatusActiveGreen),
                    Triple("Failed", stats.paymentFailedCount.toFloat(), StatusDeletedRed),
                    Triple("Pending", stats.paymentPendingCount.toFloat(), BharatGold)
                )
            )
        }
    }
}

@Composable
fun KpiSectionCard(
    title: String,
    items: List<Pair<String, String>>
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = BharatTeal, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEach { (label, value) ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BarChartCard(
    title: String,
    entries: List<Pair<String, Double>>,
    barColor: Color,
    integerValues: Boolean = false
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (entries.isEmpty()) {
                Text("No records in selected range.", style = MaterialTheme.typography.bodyMedium)
            } else {
                val maxVal = entries.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
                Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    val count = entries.size
                    val slotWidth = size.width / count
                    val barW = (slotWidth * 0.52f).coerceAtMost(44.dp.toPx())
                    entries.forEachIndexed { index, (_, value) ->
                        val ratio = (value / maxVal).toFloat().coerceIn(0f, 1f)
                        val barH = (size.height - 16f) * ratio
                        val left = index * slotWidth + (slotWidth - barW) / 2f
                        val top = size.height - barH
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, top),
                            size = Size(barW, barH.coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    entries.forEach { (label, value) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (integerValues) "${value.toInt()}" else "₹${value.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DonutChartCard(
    title: String,
    slices: List<Triple<String, Float, Color>>
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            val total = slices.sumOf { it.second.toDouble() }.toFloat()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Canvas(modifier = Modifier.size(110.dp)) {
                    val stroke = Stroke(width = 24f)
                    if (total <= 0f) {
                        drawArc(color = Color.LightGray.copy(alpha = 0.4f), startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
                    } else {
                        var startAngle = -90f
                        slices.forEach { (_, value, color) ->
                            val sweep = (value / total) * 360f
                            if (sweep > 0f) {
                                drawArc(color = color, startAngle = startAngle, sweepAngle = sweep, useCenter = false, style = stroke)
                                startAngle += sweep
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    slices.forEach { (label, value, color) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
                            Spacer(Modifier.width(8.dp))
                            Text("$label: ${value.toInt()}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HorizontalRankChartCard(
    title: String,
    entries: List<Pair<String, Double>>,
    barColor: Color
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (entries.isEmpty()) {
                Text("No verified geographic revenue recorded yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                val maxVal = entries.maxOf { it.second }.coerceAtLeast(1.0)
                entries.forEach { (name, amt) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, style = MaterialTheme.typography.bodyMedium)
                            Text("₹${amt.toInt()}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                            drawRoundRect(
                                color = Color.LightGray.copy(alpha = 0.25f),
                                size = size,
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                            val w = ((amt / maxVal).toFloat() * size.width).coerceAtLeast(8f)
                            drawRoundRect(
                                color = barColor,
                                size = Size(w, size.height),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                    }
                }
            }
        }
    }
}
