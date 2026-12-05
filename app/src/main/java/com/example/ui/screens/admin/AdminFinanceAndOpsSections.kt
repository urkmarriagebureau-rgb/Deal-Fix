package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.export.ExportFormat
import com.example.data.model.AdModelType
import com.example.data.model.AdminActivityLog
import com.example.data.model.AdminDashboardStats
import com.example.data.model.ComplaintStatus
import com.example.data.model.CustomerComplaint
import com.example.data.model.DateFilterPreset
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceLocation
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.SubscriptionStatus
import com.example.data.model.UserProfile
import com.example.data.model.VerificationRequest
import com.example.data.model.VerificationStatus
import com.example.data.model.WhatsAppDeliveryStatus
import com.example.data.model.WhatsAppLog
import com.example.data.whatsapp.WhatsAppCloudService
import com.example.ui.components.BrandLogoAvatar
import com.example.ui.theme.BharatSaffron
import com.example.ui.theme.BharatTeal
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusDeletedRed
import com.example.ui.theme.StatusSuspendedOrange
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminSubscriptionsSection(
    rechargeOnly: Boolean,
    users: List<UserProfile>,
    stats: AdminDashboardStats,
    config: PlatformConfig,
    onSaveConfig: (PlatformConfig, String, String) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    val list = if (rechargeOnly) {
        users.filter {
            val eff = it.effectiveSubscriptionStatus()
            eff == SubscriptionStatus.EXPIRED || eff == SubscriptionStatus.RECHARGE_REQUIRED || eff == SubscriptionStatus.NONE
        }
    } else users

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                if (rechargeOnly) "Recharge Management" else "Subscription Management",
                style = MaterialTheme.typography.headlineMedium,
                color = BharatTeal
            )
            Text(
                "Active: ${stats.activeSubscriptions} | Expired: ${stats.expiredSubscriptions} | Recharge Required: ${stats.rechargeRequired} | New: ${stats.newMembershipPurchases} | Renewals: ${stats.renewals}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (!rechargeOnly) {
            item {
                var trialEnabled by remember(config) { mutableStateOf(config.freeTrialEnabled) }
                var trialDaysText by remember(config) { mutableStateOf(config.freeTrialDays.toString()) }
                var trialMaxAdsText by remember(config) { mutableStateOf(config.freeTrialMaxListings.toString()) }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Free Trial Listing Time Period", style = MaterialTheme.typography.titleMedium, color = BharatTeal)
                        Text(
                            "Allow new/unpaid members to add listings for a limited trial time period (seller phone numbers stay hidden until paid).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Enable Free Trial Listings", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = trialEnabled, onCheckedChange = { trialEnabled = it })
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3L, 7L, 14L, 30L).forEach { daysOpt ->
                                FilterChip(
                                    selected = trialDaysText.toLongOrNull() == daysOpt,
                                    onClick = { trialDaysText = daysOpt.toString() },
                                    label = { Text("$daysOpt Days") }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = trialDaysText,
                                onValueChange = { trialDaysText = it },
                                label = { Text("Trial Time Period (Days)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("admin_trial_days_input")
                            )
                            OutlinedTextField(
                                value = trialMaxAdsText,
                                onValueChange = { trialMaxAdsText = it },
                                label = { Text("Max Trial Listings") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("admin_trial_max_input")
                            )
                        }
                        Button(
                            onClick = {
                                val d = (trialDaysText.toLongOrNull() ?: config.freeTrialDays).coerceIn(1L, 365L)
                                val m = (trialMaxAdsText.toLongOrNull() ?: config.freeTrialMaxListings).coerceIn(1L, 100L)
                                onSaveConfig(
                                    config.copy(
                                        freeTrialEnabled = trialEnabled,
                                        freeTrialDays = d,
                                        freeTrialMaxListings = m
                                    ),
                                    "FREE_TRIAL_SETTINGS",
                                    "Updated Free Trial: enabled=$trialEnabled, $d days, max $m listings"
                                )
                            },
                            modifier = Modifier.testTag("save_free_trial_config_button")
                        ) { Text("Save Free Trial Options") }
                    }
                }
            }

            item {
                KpiSectionCard(
                    title = "Plan-wise Revenue & Purchases",
                    items = listOf(
                        "Starter (₹${config.starterPrice.toInt()})" to "${stats.starter100Count} / ₹${stats.starter100Revenue.toInt()}",
                        "Basic (₹${config.basicPrice.toInt()})" to "${stats.basic500Count} / ₹${stats.basic500Revenue.toInt()}",
                        "Premium (₹${config.premiumPrice.toInt()})" to "${stats.premium799Count} / ₹${stats.premium799Revenue.toInt()}",
                        "Business (₹${config.businessPrice.toInt()})" to "${stats.business999Count} / ₹${stats.business999Revenue.toInt()}"
                    )
                )
            }
        }
        items(list, key = { it.userId }) { u ->
            val eff = u.effectiveSubscriptionStatus()
            val exp = if (u.subscriptionExpiryMillis > 0L) dateFmt.format(Date(u.subscriptionExpiryMillis)) else "N/A"
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${u.displayName} (${u.memberId})", style = MaterialTheme.typography.titleMedium)
                        Text("Plan: ${u.resolvedPlan().label} • Status: ${eff.label} • Expiry: $exp", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (eff == SubscriptionStatus.EXPIRED || eff == SubscriptionStatus.RECHARGE_REQUIRED) {
                        Text("RECHARGE DUE", color = StatusSuspendedOrange, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminTransactionsSection(
    transactions: List<PaymentTransaction>,
    stats: AdminDashboardStats,
    onApproveRefund: (PaymentTransaction, Double, String) -> Unit,
    onExport: (ExportFormat) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var methodFilter by remember { mutableStateOf<PaymentMethod?>(null) }
    var planFilter by remember { mutableStateOf("ALL") }
    var receiptTx by remember { mutableStateOf<PaymentTransaction?>(null) }
    var refundTarget by remember { mutableStateOf<PaymentTransaction?>(null) }
    var refundAmtText by remember { mutableStateOf("") }
    var refundReason by remember { mutableStateOf("") }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.ENGLISH) }
    val filtered = transactions.filter { tx ->
        val q = search.trim().lowercase()
        val matchSearch = q.isBlank() || tx.id.lowercase().contains(q) || tx.memberId.lowercase().contains(q) || tx.gatewayReference.lowercase().contains(q)
        val matchMethod = methodFilter == null || tx.resolvedPaymentMethod() == methodFilter
        val matchPlan = planFilter == "ALL" || tx.planName.contains(planFilter, ignoreCase = true)
        matchSearch && matchMethod && matchPlan
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Payment Transactions", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportFormat.entries.forEach { fmt -> OutlinedButton(onClick = { onExport(fmt) }) { Text(fmt.label) } }
                }
            }
            Text(
                "Gross: ₹${stats.grossCollection.toInt()} | Refunds: ₹${stats.refundAmount.toInt()} | Gateway Fees: ₹${stats.gatewayCharges.toInt()} | Net Revenue: ₹${stats.netRevenue.toInt()}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search Transaction ID, Member ID, or Gateway Ref") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = methodFilter == null, onClick = { methodFilter = null }, label = { Text("All Methods") })
                PaymentMethod.entries.forEach { m ->
                    FilterChip(selected = methodFilter == m, onClick = { methodFilter = m }, label = { Text(m.label) })
                }
                listOf("ALL", "Starter", "Basic", "Premium", "Business").forEach { p ->
                    FilterChip(selected = planFilter == p, onClick = { planFilter = p }, label = { Text(p) })
                }
            }
        }
        items(filtered, key = { it.id }) { tx ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${tx.planName} • ₹${tx.amount}", style = MaterialTheme.typography.titleMedium)
                        Text(tx.paymentStatus, color = if (tx.resolvedPaymentStatus() == PaymentStatus.SUCCESSFUL) StatusActiveGreen else StatusSuspendedOrange, style = MaterialTheme.typography.labelLarge)
                    }
                    Text("Txn: ${tx.id} | Member: ${tx.memberName} (${tx.memberId})", style = MaterialTheme.typography.labelSmall)
                    Text("Gateway: ${tx.paymentGateway} (${tx.paymentMethod}) | Ref: ${tx.gatewayReference}", style = MaterialTheme.typography.bodyMedium)
                    Text("Date: ${tx.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "—"} | Refund: ${tx.refundStatus} (₹${tx.refundAmount})", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { receiptTx = tx }) { Text("Digital Receipt") }
                        if (tx.resolvedPaymentStatus() == PaymentStatus.SUCCESSFUL && tx.refundAmount < tx.amount) {
                            OutlinedButton(onClick = {
                                refundAmtText = tx.amount.toInt().toString()
                                refundReason = ""
                                refundTarget = tx
                            }) { Text("Approve Refund", color = StatusDeletedRed) }
                        }
                    }
                }
            }
        }
    }

    if (receiptTx != null) {
        val tx = receiptTx!!
        AlertDialog(
            onDismissRequest = { receiptTx = null },
            title = { Text("Digital Receipt • ${tx.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Member: ${tx.memberName} (${tx.memberId})")
                    Text("Product: ${tx.planName} [${tx.productType}]")
                    Text("Amount: ₹${tx.amount} | Gateway Charges: ₹${tx.gatewayCharges}")
                    Text("Method: ${tx.paymentMethod} | Gateway: ${tx.paymentGateway}")
                    Text("Gateway Ref: ${tx.gatewayReference}")
                    Text("Status: ${tx.paymentStatus} | Refunded: ₹${tx.refundAmount}")
                }
            },
            confirmButton = { Button(onClick = { receiptTx = null }) { Text("Close") } }
        )
    }

    if (refundTarget != null) {
        val tx = refundTarget!!
        AlertDialog(
            onDismissRequest = { refundTarget = null },
            title = { Text("Approve Refund for ${tx.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = refundAmtText, onValueChange = { refundAmtText = it }, label = { Text("Refund Amount (Max ₹${tx.amount})") })
                    OutlinedTextField(value = refundReason, onValueChange = { refundReason = it }, label = { Text("Refund Reason") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = refundAmtText.toDoubleOrNull() ?: tx.amount
                        onApproveRefund(tx, amt, refundReason.ifBlank { "Administrator approved refund" })
                        refundTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDeletedRed)
                ) { Text("Process Refund") }
            },
            dismissButton = { TextButton(onClick = { refundTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminRevenueDashboardSection(
    stats: AdminDashboardStats,
    config: PlatformConfig,
    onSaveConfig: (PlatformConfig, String, String) -> Unit
) {
    var starterP by remember(config) { mutableStateOf(config.starterPrice.toInt().toString()) }
    var basicP by remember(config) { mutableStateOf(config.basicPrice.toInt().toString()) }
    var premiumP by remember(config) { mutableStateOf(config.premiumPrice.toInt().toString()) }
    var businessP by remember(config) { mutableStateOf(config.businessPrice.toInt().toString()) }
    var boost3 by remember(config) { mutableStateOf(config.boost3dPrice.toInt().toString()) }
    var boost7 by remember(config) { mutableStateOf(config.boost7dPrice.toInt().toString()) }
    var boost15 by remember(config) { mutableStateOf(config.boost15dPrice.toInt().toString()) }
    var boost30 by remember(config) { mutableStateOf(config.boost30dPrice.toInt().toString()) }
    var leadP by remember(config) { mutableStateOf(config.leadPackagePrice.toInt().toString()) }
    var dealerP by remember(config) { mutableStateOf(config.dealerPackagePrice.toInt().toString()) }
    var bulkP by remember(config) { mutableStateOf(config.bulkPackagePrice.toInt().toString()) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Revenue Dashboard & Financial Controls", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
        }
        item {
            KpiSectionCard(
                title = "Verified Revenue Breakdown (Excludes Pending/Failed)",
                items = listOf(
                    "Gross Collection" to "₹${stats.grossCollection.toInt()}",
                    "Refunds" to "₹${stats.refundAmount.toInt()}",
                    "Gateway Charges" to "₹${stats.gatewayCharges.toInt()}",
                    "Net Revenue" to "₹${stats.netRevenue.toInt()}",
                    "Product Rev" to "₹${stats.productModelRevenue.toInt()}",
                    "Business Rev" to "₹${stats.businessModelRevenue.toInt()}",
                    "Service Rev" to "₹${stats.serviceModelRevenue.toInt()}",
                    "Boost Rev" to "₹${stats.boostRevenue.toInt()}",
                    "Featured Rev" to "₹${stats.featuredRevenue.toInt()}",
                    "Verification Rev" to "₹${stats.verificationRevenue.toInt()}"
                )
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Configurable Plans, Boosts & Future Revenue Packages", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = starterP, onValueChange = { starterP = it }, label = { Text("Starter (10d)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = basicP, onValueChange = { basicP = it }, label = { Text("Basic (3m)") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = premiumP, onValueChange = { premiumP = it }, label = { Text("Premium (6m)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = businessP, onValueChange = { businessP = it }, label = { Text("Business (12m)") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = boost3, onValueChange = { boost3 = it }, label = { Text("Boost 3d") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = boost7, onValueChange = { boost7 = it }, label = { Text("Boost 7d") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = boost15, onValueChange = { boost15 = it }, label = { Text("Boost 15d") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = boost30, onValueChange = { boost30 = it }, label = { Text("Boost 30d") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = leadP, onValueChange = { leadP = it }, label = { Text("Lead Pkg") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = dealerP, onValueChange = { dealerP = it }, label = { Text("Dealer Sub") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bulkP, onValueChange = { bulkP = it }, label = { Text("Bulk Ads") }, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    starterPrice = starterP.toDoubleOrNull() ?: config.starterPrice,
                                    basicPrice = basicP.toDoubleOrNull() ?: config.basicPrice,
                                    premiumPrice = premiumP.toDoubleOrNull() ?: config.premiumPrice,
                                    businessPrice = businessP.toDoubleOrNull() ?: config.businessPrice,
                                    boost3dPrice = boost3.toDoubleOrNull() ?: config.boost3dPrice,
                                    boost7dPrice = boost7.toDoubleOrNull() ?: config.boost7dPrice,
                                    boost15dPrice = boost15.toDoubleOrNull() ?: config.boost15dPrice,
                                    boost30dPrice = boost30.toDoubleOrNull() ?: config.boost30dPrice,
                                    leadPackagePrice = leadP.toDoubleOrNull() ?: config.leadPackagePrice,
                                    dealerPackagePrice = dealerP.toDoubleOrNull() ?: config.dealerPackagePrice,
                                    bulkPackagePrice = bulkP.toDoubleOrNull() ?: config.bulkPackagePrice
                                ),
                                "SUBSCRIPTION_MODIFY",
                                "Updated subscription, boost & package pricing"
                            )
                        }
                    ) { Text("Save Revenue Pricing") }
                }
            }
        }
    }
}

@Composable
fun AdminVerificationsSection(
    requests: List<VerificationRequest>,
    onReview: (VerificationRequest, Boolean, String) -> Unit
) {
    var notesMap by remember { mutableStateOf(mapOf<String, String>()) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Business Verification Applications", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
            Text("Paid verification applications require manual document review before issuing a Verified Business Badge.", style = MaterialTheme.typography.bodyMedium)
        }
        items(requests, key = { it.id }) { req ->
            val note = notesMap[req.id] ?: ""
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(req.businessName, style = MaterialTheme.typography.titleMedium)
                        Text(req.resolvedStatus().label, fontWeight = FontWeight.Bold, color = BharatSaffron)
                    }
                    Text("Member: ${req.memberId} | Doc: ${req.documentType} (${req.documentNumber})", style = MaterialTheme.typography.bodyMedium)
                    Text("Payment Ref Txn: ${req.transactionId} | Notes: ${req.documentNotes}", style = MaterialTheme.typography.bodyMedium)
                    if (req.resolvedStatus() == VerificationStatus.PENDING_REVIEW) {
                        OutlinedTextField(
                            value = note,
                            onValueChange = { notesMap = notesMap + (req.id to it) },
                            label = { Text("Verification Review Notes") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onReview(req, true, note.ifBlank { "Documents verified & approved" }) },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusActiveGreen)
                            ) { Text("Approve Badge") }
                            OutlinedButton(onClick = { onReview(req, false, note.ifBlank { "Document mismatch" }) }) {
                                Text("Reject", color = StatusDeletedRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminWhatsAppSection(
    logs: List<WhatsAppLog>,
    config: PlatformConfig,
    onSaveConfig: (PlatformConfig, String, String) -> Unit,
    onRetryLog: (WhatsAppLog) -> Unit
) {
    var autoEnabled by remember(config) { mutableStateOf(config.autoWelcomeEnabled) }
    var template by remember(config) { mutableStateOf(config.whatsappTemplate) }
    var search by remember { mutableStateOf("") }

    val filtered = logs.filter { l ->
        val q = search.trim().lowercase()
        q.isBlank() || l.memberId.lowercase().contains(q) || l.mobileNumber.lowercase().contains(q) || l.userName.lowercase().contains(q)
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("WhatsApp Notifications", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
            Text("Official WhatsApp Business Cloud API • ${WhatsAppCloudService.CONFIGURED_SENDER_NUMBER} • Template: ${WhatsAppCloudService.TEMPLATE_NAME}", style = MaterialTheme.typography.bodyMedium)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Automatic Welcome Message Enabled", style = MaterialTheme.typography.titleMedium)
                        Switch(checked = autoEnabled, onCheckedChange = { autoEnabled = it })
                    }
                    OutlinedTextField(
                        value = template,
                        onValueChange = { template = it },
                        label = { Text("Approved Welcome Template") },
                        minLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveConfig(
                                config.copy(autoWelcomeEnabled = autoEnabled, whatsappTemplate = template),
                                "WHATSAPP_TEMPLATE_CHANGE",
                                "Updated WhatsApp auto-welcome toggle ($autoEnabled) and template"
                            )
                        }
                    ) { Text("Save WhatsApp Settings") }
                }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search by Member ID or Mobile Number") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.id }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${log.userName} (${log.memberId})", style = MaterialTheme.typography.titleMedium)
                        Text(
                            log.resolvedDeliveryStatus().label,
                            fontWeight = FontWeight.Bold,
                            color = if (log.resolvedDeliveryStatus() == WhatsAppDeliveryStatus.SENT) StatusActiveGreen else StatusSuspendedOrange
                        )
                    }
                    val displaySender = if (log.senderNumber.any { it.isDigit() }) "DEAL FIX Official Desk" else log.senderNumber
                    Text("To: ${log.mobileNumber} | Sender: $displaySender", style = MaterialTheme.typography.bodyMedium)
                    if (!log.gatewayMessageId.isNullOrBlank()) Text("Delivery Ref: ${log.gatewayMessageId}", style = MaterialTheme.typography.labelSmall)
                    if (!log.errorReason.isNullOrBlank()) Text("Note: ${log.errorReason}", style = MaterialTheme.typography.bodyMedium, color = StatusDeletedRed)
                    if (log.resolvedDeliveryStatus() == WhatsAppDeliveryStatus.FAILED || log.resolvedDeliveryStatus() == WhatsAppDeliveryStatus.PENDING_CONFIG) {
                        OutlinedButton(onClick = { onRetryLog(log) }) { Text("Retry Dispatch (${log.retryCount})") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCatalogAndOpsSection(
    mode: String, // "CATEGORIES", "LOCATIONS", "COMPLAINTS", "REPORTS", "LOGS", "SETTINGS"
    categories: List<MarketplaceCategory>,
    locations: List<MarketplaceLocation>,
    complaints: List<CustomerComplaint>,
    logs: List<AdminActivityLog>,
    stats: AdminDashboardStats,
    config: PlatformConfig,
    selectedPreset: DateFilterPreset,
    onSelectPreset: (DateFilterPreset) -> Unit,
    onExport: (ExportFormat) -> Unit,
    onAddCategory: (AdModelType, String) -> Unit,
    onToggleCategory: (MarketplaceCategory) -> Unit,
    onAddLocation: (String, String, String, String) -> Unit,
    onToggleLocation: (MarketplaceLocation) -> Unit,
    onResolveComplaint: (CustomerComplaint, ComplaintStatus, String) -> Unit,
    onSaveConfig: (PlatformConfig, String, String) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.ENGLISH) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (mode) {
            "CATEGORIES" -> {
                item {
                    var model by remember { mutableStateOf(AdModelType.PRODUCT) }
                    var catName by remember { mutableStateOf("") }
                    Text("Category Management", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
                    Spacer(Modifier.padding(4.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdModelType.entries.forEach { m ->
                                    FilterChip(selected = model == m, onClick = { model = m }, label = { Text(m.label) })
                                }
                            }
                            OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("New Category Name") }, modifier = Modifier.fillMaxWidth())
                            Button(onClick = { if (catName.trim().length >= 2) { onAddCategory(model, catName); catName = "" } }) { Text("Add Category") }
                        }
                    }
                }
                items(categories, key = { it.id }) { cat ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(cat.name, style = MaterialTheme.typography.titleMedium)
                                Text(cat.resolvedModelType().label, style = MaterialTheme.typography.labelSmall)
                            }
                            Switch(checked = cat.active, onCheckedChange = { onToggleCategory(cat) })
                        }
                    }
                }
            }

            "LOCATIONS" -> {
                item {
                    var st by remember { mutableStateOf("") }
                    var dist by remember { mutableStateOf("") }
                    var cty by remember { mutableStateOf("") }
                    var loc by remember { mutableStateOf("") }
                    Text("India Location Management", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = st, onValueChange = { st = it }, label = { Text("State") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = dist, onValueChange = { dist = it }, label = { Text("District") }, modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = cty, onValueChange = { cty = it }, label = { Text("City / Town") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Locality") }, modifier = Modifier.weight(1f))
                            }
                            Button(onClick = {
                                if (st.isNotBlank() && dist.isNotBlank() && cty.isNotBlank() && loc.isNotBlank()) {
                                    onAddLocation(st, dist, cty, loc)
                                    st = ""; dist = ""; cty = ""; loc = ""
                                }
                            }) { Text("Add Location") }
                        }
                    }
                }
                items(locations, key = { it.id }) { l ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${l.locality}, ${l.city}, ${l.district}, ${l.state}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Switch(checked = l.active, onCheckedChange = { onToggleLocation(l) })
                        }
                    }
                }
            }

            "COMPLAINTS" -> {
                item { Text("Customer Complaints & Appeals", style = MaterialTheme.typography.headlineMedium, color = BharatTeal) }
                items(complaints, key = { it.id }) { c ->
                    var reply by remember(c.id) { mutableStateOf(c.adminReply ?: "") }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(c.subject, style = MaterialTheme.typography.titleMedium)
                                Text(c.resolvedStatus().label, fontWeight = FontWeight.Bold, color = BharatSaffron)
                            }
                            Text("By: ${c.userName} (${c.memberId})", style = MaterialTheme.typography.labelSmall)
                            Text(c.description, style = MaterialTheme.typography.bodyMedium)
                            OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Admin Reply") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onResolveComplaint(c, ComplaintStatus.RESOLVED, reply) }) { Text("Resolve") }
                                OutlinedButton(onClick = { onResolveComplaint(c, ComplaintStatus.DISMISSED, reply) }) { Text("Dismiss") }
                            }
                        }
                    }
                }
            }

            "REPORTS" -> {
                item {
                    Text("Reports & Analytics Export", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
                    Spacer(Modifier.padding(4.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateFilterPreset.entries.filter { it != DateFilterPreset.CUSTOM }.forEach { preset ->
                            FilterChip(selected = selectedPreset == preset, onClick = { onSelectPreset(preset) }, label = { Text(preset.label) })
                        }
                    }
                    Spacer(Modifier.padding(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportFormat.entries.forEach { fmt ->
                            Button(onClick = { onExport(fmt) }) { Text("Download ${fmt.label}") }
                        }
                    }
                }
                item {
                    HorizontalRankChartCard("State-wise Revenue (₹)", stats.stateWiseRevenue, BharatTeal)
                }
                item {
                    HorizontalRankChartCard("City-wise Revenue (₹)", stats.cityWiseRevenue, BharatSaffron)
                }
            }

            "LOGS" -> {
                item {
                    Text("Admin Activity & Security Logs", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
                    Text("Immutable audit trail of every administrative login, profile, ad, payment, and config action.", style = MaterialTheme.typography.bodyMedium)
                }
                items(logs, key = { it.id }) { log ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.action, style = MaterialTheme.typography.titleMedium, color = BharatTeal)
                                Text(log.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "—", style = MaterialTheme.typography.labelSmall)
                            }
                            Text("Admin: ${log.adminEmail} | Affected ID: ${log.affectedId}", style = MaterialTheme.typography.labelSmall)
                            Text("Status: ${log.previousStatus} → ${log.newStatus}", style = MaterialTheme.typography.bodyMedium)
                            if (log.reason.isNotBlank()) Text("Reason: ${log.reason}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            "SETTINGS" -> {
                item {
                    val context = LocalContext.current
                    var brandName by remember(config) { mutableStateOf(config.effectiveBrandName()) }
                    var brandLogoUri by remember(config) { mutableStateOf(config.brandLogoUri) }
                    var freeTrialEnabled by remember(config) { mutableStateOf(config.freeTrialEnabled) }
                    var freeTrialDays by remember(config) { mutableStateOf(config.freeTrialDays.toString()) }
                    var freeTrialMax by remember(config) { mutableStateOf(config.freeTrialMaxListings.toString()) }
                    var websiteUrl by remember(config) { mutableStateOf(config.websiteUrl) }
                    var feePercent by remember(config) { mutableStateOf(config.gatewayFeePercent.toString()) }

                    val logoPicker = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.PickVisualMedia()
                    ) { uri ->
                        if (uri != null) {
                            runCatching {
                                val destFile = File(context.filesDir, "brand_logo_${System.currentTimeMillis()}.jpg")
                                context.contentResolver.openInputStream(uri)?.use { input ->
                                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                                }
                                brandLogoUri = Uri.fromFile(destFile).toString()
                            }.onFailure {
                                brandLogoUri = uri.toString()
                            }
                        }
                    }

                    Text("Brand, Logo & Website Settings", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Brand Identity & Logo", style = MaterialTheme.typography.titleMedium, color = BharatTeal)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BrandLogoAvatar(
                                    brandLogoUri = brandLogoUri,
                                    brandName = brandName.ifBlank { "DEAL FIX" },
                                    size = 64.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(brandName.ifBlank { "DEAL FIX" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (brandLogoUri.isBlank()) "Default brand icon active" else "Custom brand logo selected",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = brandName,
                                onValueChange = { brandName = it },
                                label = { Text("Brand Name (e.g. DEAL FIX)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_brand_name_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = {
                                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.height(48.dp).testTag("admin_pick_logo_button")
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick Logo")
                                }
                                OutlinedButton(
                                    onClick = { brandLogoUri = "" },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reset")
                                }
                            }
                            OutlinedTextField(
                                value = brandLogoUri,
                                onValueChange = { brandLogoUri = it },
                                label = { Text("Logo Image URL (https://...) or picked image path") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_brand_logo_url_input")
                            )
                            HorizontalDivider()
                            Text("Free Trial Listing Time Period", style = MaterialTheme.typography.titleMedium, color = BharatTeal)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Enable Free Trial for Adding Listings", style = MaterialTheme.typography.bodyLarge)
                                Switch(checked = freeTrialEnabled, onCheckedChange = { freeTrialEnabled = it })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = freeTrialDays,
                                    onValueChange = { freeTrialDays = it },
                                    label = { Text("Trial Time Period (Days)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = freeTrialMax,
                                    onValueChange = { freeTrialMax = it },
                                    label = { Text("Max Trial Listings") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider()
                            OutlinedTextField(value = websiteUrl, onValueChange = { websiteUrl = it }, label = { Text("Website URL (used in WhatsApp template)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = feePercent, onValueChange = { feePercent = it }, label = { Text("Payment Gateway Charge (%)") }, modifier = Modifier.fillMaxWidth())
                            Text(
                                "Sender Channel: ${WhatsAppCloudService.CONFIGURED_SENDER_NUMBER}\nConfigure WHATSAPP_PHONE_NUMBER_ID & WHATSAPP_ACCESS_TOKEN in AI Studio Secrets for live Cloud API delivery.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = {
                                    val cleanBrand = brandName.trim().ifBlank { "DEAL FIX" }
                                    val d = (freeTrialDays.toLongOrNull() ?: config.freeTrialDays).coerceIn(1L, 365L)
                                    val m = (freeTrialMax.toLongOrNull() ?: config.freeTrialMaxListings).coerceIn(1L, 100L)
                                    onSaveConfig(
                                        config.copy(
                                            brandName = cleanBrand,
                                            brandLogoUri = brandLogoUri.trim(),
                                            freeTrialEnabled = freeTrialEnabled,
                                            freeTrialDays = d,
                                            freeTrialMaxListings = m,
                                            websiteUrl = websiteUrl,
                                            gatewayFeePercent = feePercent.toDoubleOrNull() ?: config.gatewayFeePercent
                                        ),
                                        "SETTINGS_UPDATE",
                                        "Updated brand ($cleanBrand), logo, free trial ($d days), website URL & gateway fee %"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_website_settings_button")
                            ) { Text("Save Brand, Trial & Website Settings") }
                        }
                    }
                }
            }
        }
    }
}
