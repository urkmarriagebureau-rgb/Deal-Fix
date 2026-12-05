package com.example.ui.screens.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AdModelType
import com.example.data.model.AdStatus
import com.example.data.model.Advertisement
import com.example.data.model.PaymentTransaction
import com.example.data.model.ProfileStatus
import com.example.data.model.UserProfile
import com.example.data.model.maskPhoneNumberForDisplay
import com.example.ui.components.AdStatusBadge
import com.example.ui.components.FeaturedBadge
import com.example.ui.components.ProfileStatusBadge
import com.example.ui.components.VerifiedBusinessBadge
import com.example.ui.theme.BharatTeal
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusDeletedRed
import com.example.ui.theme.StatusSuspendedOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminUsersSection(
    title: String,
    users: List<UserProfile>,
    allAds: List<Advertisement>,
    allTransactions: List<PaymentTransaction>,
    lockedStatusFilter: ProfileStatus? = null,
    onActivate: (UserProfile, String) -> Unit,
    onSuspend: (UserProfile, String) -> Unit,
    onDelete: (UserProfile, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember(lockedStatusFilter) { mutableStateOf(lockedStatusFilter) }
    var inspectedUser by remember { mutableStateOf<UserProfile?>(null) }
    var suspendTarget by remember { mutableStateOf<UserProfile?>(null) }
    var deleteTarget by remember { mutableStateOf<UserProfile?>(null) }
    var reasonInput by remember { mutableStateOf("") }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }

    val filtered = users.filter { u ->
        val matchesStatus = statusFilter == null || u.resolvedProfileStatus() == statusFilter
        val q = search.trim().lowercase()
        val matchesSearch = q.isBlank() ||
            u.memberId.lowercase().contains(q) ||
            u.displayName.lowercase().contains(q) ||
            u.email.lowercase().contains(q) ||
            u.mobileNumber.lowercase().contains(q) ||
            u.city.lowercase().contains(q) ||
            u.state.lowercase().contains(q)
        matchesStatus && matchesSearch
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
            Text("Showing ${filtered.size} of ${users.size} registered members", style = MaterialTheme.typography.bodyMedium)
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                label = { Text("Search by Member ID, Name, Email, Mobile, City") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_user_search")
            )
            if (lockedStatusFilter == null) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All") })
                    ProfileStatus.entries.forEach { st ->
                        FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st.label) })
                    }
                }
            }
        }

        // 14-Column Scrollable Summary Table
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        listOf(
                            "Member ID" to 96.dp,
                            "Photo" to 48.dp,
                            "Display Name" to 140.dp,
                            "Email" to 170.dp,
                            "Mobile" to 140.dp,
                            "User Type" to 110.dp,
                            "State" to 100.dp,
                            "District" to 100.dp,
                            "City / Town" to 100.dp,
                            "Reg Date" to 96.dp,
                            "Plan" to 88.dp,
                            "Expiry" to 96.dp,
                            "Status" to 100.dp,
                            "Actions" to 260.dp
                        ).forEach { (col, w) ->
                            Text(col, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.width(w))
                        }
                    }
                    HorizontalDivider()
                    filtered.forEach { u ->
                        val regStr = u.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "—"
                        val expStr = if (u.subscriptionExpiryMillis > 0L) dateFmt.format(Date(u.subscriptionExpiryMillis)) else "—"
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(u.memberId, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(96.dp))
                            Box(modifier = Modifier.width(48.dp)) {
                                if (!u.photoUrl.isNullOrBlank()) {
                                    AsyncImage(model = u.photoUrl, contentDescription = u.displayName, contentScale = ContentScale.Crop, modifier = Modifier.size(32.dp).clip(CircleShape))
                                } else {
                                    Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(32.dp))
                                }
                            }
                            Text(u.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(140.dp))
                            Text(u.email, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(170.dp))
                            val phoneDisplay = if (u.hasValidPaidMembership()) u.mobileNumber else maskPhoneNumberForDisplay(u.mobileNumber)
                            Text(phoneDisplay, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(140.dp))
                            Text(u.resolvedUserType().label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(110.dp))
                            Text(u.state, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(100.dp))
                            Text(u.district, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(100.dp))
                            Text(u.city, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(100.dp))
                            Text(regStr, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(96.dp))
                            Text(u.resolvedPlan().label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(88.dp))
                            Text(expStr, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(96.dp))
                            Box(modifier = Modifier.width(100.dp)) { ProfileStatusBadge(u.resolvedProfileStatus()) }
                            Row(modifier = Modifier.width(260.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { inspectedUser = u }) { Text("View") }
                                if (u.resolvedProfileStatus() != ProfileStatus.ACTIVE && u.resolvedProfileStatus() != ProfileStatus.DELETED) {
                                    Button(
                                        onClick = { onActivate(u, "Activated after administrator review") },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusActiveGreen)
                                    ) { Text("Activate") }
                                }
                                if (u.resolvedProfileStatus() == ProfileStatus.ACTIVE) {
                                    Button(
                                        onClick = { reasonInput = ""; suspendTarget = u },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuspendedOrange)
                                    ) { Text("Suspend") }
                                }
                                if (u.resolvedProfileStatus() != ProfileStatus.DELETED) {
                                    OutlinedButton(onClick = { reasonInput = ""; deleteTarget = u }) {
                                        Text("Delete", color = StatusDeletedRed)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    }
                }
            }
        }
    }

    if (inspectedUser != null) {
        val u = inspectedUser!!
        val userAds = allAds.filter { it.sellerUid == u.userId }
        val userTx = allTransactions.filter { it.userId == u.userId }
        AlertDialog(
            onDismissRequest = { inspectedUser = null },
            title = { Text("Member Profile: ${u.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val paidValid = u.hasValidPaidMembership()
                    val visiblePhone = if (paidValid) {
                        "${u.mobileNumber} (Valid till ${dateFmt.format(Date(u.subscriptionExpiryMillis))})"
                    } else {
                        maskPhoneNumberForDisplay(u.mobileNumber)
                    }
                    Text("Member ID: ${u.memberId} | Status: ${u.profileStatus}")
                    Text("Email: ${u.email} | Mobile: $visiblePhone")
                    Text("Type: ${u.resolvedUserType().label} | Verified: ${u.businessVerified}")
                    Text("Location: ${u.locality}, ${u.city}, ${u.district}, ${u.state}")
                    if (!u.businessName.isNullOrBlank()) Text("Business: ${u.businessName} (${u.businessAddress.orEmpty()})")
                    Text("Subscription: ${u.resolvedPlan().label} (${u.effectiveSubscriptionStatus().label})")
                    Text("Ads Posted: ${userAds.size} (Products: ${userAds.count { it.resolvedModelType() == AdModelType.PRODUCT }}, Businesses: ${userAds.count { it.resolvedModelType() == AdModelType.BUSINESS }}, Services: ${userAds.count { it.resolvedModelType() == AdModelType.SERVICE }})")
                    Text("Transactions: ${userTx.size} (Total ₹${userTx.sumOf { it.amount }.toInt()})")
                    if (!u.suspensionReason.isNullOrBlank()) Text("Suspension/Delete Reason: ${u.suspensionReason}")
                }
            },
            confirmButton = { Button(onClick = { inspectedUser = null }) { Text("Close") } }
        )
    }

    if (suspendTarget != null) {
        val u = suspendTarget!!
        AlertDialog(
            onDismissRequest = { suspendTarget = null },
            title = { Text("Suspend ${u.displayName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Suspending will disable publishing, hide active listings, and restrict messaging.")
                    OutlinedTextField(value = reasonInput, onValueChange = { reasonInput = it }, label = { Text("Suspension Reason (Required)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reasonInput.isNotBlank()) {
                            onSuspend(u, reasonInput)
                            suspendTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuspendedOrange)
                ) { Text("Confirm Suspend") }
            },
            dismissButton = { TextButton(onClick = { suspendTarget = null }) { Text("Cancel") } }
        )
    }

    if (deleteTarget != null) {
        val u = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Permanently Delete & Anonymize ${u.memberId}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("WARNING: This permanently anonymizes personal information and disables all listings while preserving financial transaction records for legal audit compliance.", color = StatusDeletedRed)
                    OutlinedTextField(value = reasonInput, onValueChange = { reasonInput = it }, label = { Text("Deletion Reason") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(u, reasonInput.ifBlank { "Administrator deletion" })
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDeletedRed)
                ) { Text("Confirm Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminAdsSection(
    title: String,
    ads: List<Advertisement>,
    users: List<UserProfile>,
    lockedModelType: AdModelType? = null,
    onlyFeatured: Boolean = false,
    onUpdateStatus: (Advertisement, AdStatus, String, String) -> Unit,
    onToggleFeatured: (Advertisement, Boolean, String) -> Unit,
    onEditAd: (Advertisement, String, Double, String, String, String) -> Unit
) {
    var filterStatus by remember { mutableStateOf<String>("ALL") }
    var inspectedAd by remember { mutableStateOf<Advertisement?>(null) }
    var inspectedSeller by remember { mutableStateOf<UserProfile?>(null) }
    var suspendTarget by remember { mutableStateOf<Advertisement?>(null) }
    var deleteTarget by remember { mutableStateOf<Advertisement?>(null) }
    var editTarget by remember { mutableStateOf<Advertisement?>(null) }
    var reason by remember { mutableStateOf("") }

    val baseList = ads.filter { ad ->
        (lockedModelType == null || ad.resolvedModelType() == lockedModelType) &&
            (!onlyFeatured || ad.featured)
    }
    val filtered = baseList.filter { ad ->
        when (filterStatus) {
            "ALL" -> true
            "FEATURED" -> ad.featured
            else -> ad.resolvedStatus().name == filterStatus
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
            Text("${filtered.size} advertisements matching filters", style = MaterialTheme.typography.bodyMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL", "ACTIVE", "SUSPENDED", "PENDING", "EXPIRED", "DELETED", "FEATURED").forEach { f ->
                    FilterChip(selected = filterStatus == f, onClick = { filterStatus = f }, label = { Text(f) })
                }
            }
        }

        items(filtered, key = { it.id }) { ad ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(ad.id, style = MaterialTheme.typography.labelSmall)
                                if (ad.featured) FeaturedBadge()
                                if (ad.businessVerified) VerifiedBusinessBadge()
                            }
                            Text(ad.title, style = MaterialTheme.typography.titleMedium)
                            Text("${ad.category} (${ad.resolvedModelType().label}) • ${ad.priceLabel}", style = MaterialTheme.typography.bodyMedium)
                            Text("Seller: ${ad.sellerName} (${ad.sellerMemberId}) • ${ad.city}, ${ad.state}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AdStatusBadge(ad.resolvedStatus())
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { inspectedAd = ad }) { Text("1.View") }
                        if (ad.resolvedStatus() == AdStatus.PENDING) {
                            Button(onClick = { onUpdateStatus(ad, AdStatus.ACTIVE, "Approved by Admin", "AD_APPROVE") }) { Text("2.Approve") }
                        }
                        if (ad.resolvedStatus() != AdStatus.ACTIVE && ad.resolvedStatus() != AdStatus.DELETED) {
                            Button(
                                onClick = { onUpdateStatus(ad, AdStatus.ACTIVE, "Activated by Admin", "AD_ACTIVATE") },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusActiveGreen)
                            ) { Text("3.Activate") }
                        }
                        if (ad.resolvedStatus() == AdStatus.ACTIVE) {
                            Button(
                                onClick = { reason = ""; suspendTarget = ad },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuspendedOrange)
                            ) { Text("4.Suspend") }
                        }
                        if (ad.resolvedStatus() != AdStatus.DELETED) {
                            OutlinedButton(onClick = { deleteTarget = ad }) { Text("5.Delete", color = StatusDeletedRed) }
                        } else {
                            Button(onClick = { onUpdateStatus(ad, AdStatus.ACTIVE, "Restored by Admin", "AD_RESTORE") }) { Text("6.Restore") }
                        }
                        if (!ad.featured) {
                            OutlinedButton(onClick = { onToggleFeatured(ad, true, "Featured by Admin") }) { Text("7.Feature") }
                        } else {
                            OutlinedButton(onClick = { onToggleFeatured(ad, false, "Featured removed by Admin") }) { Text("8.Unfeature") }
                        }
                        OutlinedButton(onClick = { editTarget = ad }) { Text("9.Edit") }
                        OutlinedButton(onClick = { inspectedSeller = users.firstOrNull { it.userId == ad.sellerUid } }) { Text("10.Seller") }
                    }
                }
            }
        }
    }

    if (inspectedAd != null) {
        val ad = inspectedAd!!
        AlertDialog(
            onDismissRequest = { inspectedAd = null },
            title = { Text(ad.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Ad ID: ${ad.id} | Status: ${ad.status}")
                    Text("Model: ${ad.resolvedModelType().label} | Category: ${ad.category}")
                    Text("Price: ${ad.priceLabel} | Condition: ${ad.condition}")
                    val sellerUser = users.firstOrNull { it.userId == ad.sellerUid }
                    val phoneLabel = if (sellerUser?.hasValidPaidMembership() == true) {
                        ad.sellerPhone
                    } else {
                        maskPhoneNumberForDisplay(ad.sellerPhone)
                    }
                    Text("Seller: ${ad.sellerName} (${ad.sellerMemberId}) | $phoneLabel")
                    Text("Location: ${ad.locality}, ${ad.city}, ${ad.district}, ${ad.state}")
                    Text("Description: ${ad.description}")
                    if (!ad.suspensionReason.isNullOrBlank()) Text("Suspension Reason: ${ad.suspensionReason}")
                }
            },
            confirmButton = { Button(onClick = { inspectedAd = null }) { Text("Close") } }
        )
    }

    if (inspectedSeller != null) {
        val u = inspectedSeller!!
        val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
        val sellerPhone = if (u.hasValidPaidMembership()) {
            "${u.mobileNumber} (Valid till ${dateFmt.format(Date(u.subscriptionExpiryMillis))})"
        } else {
            maskPhoneNumberForDisplay(u.mobileNumber)
        }
        AlertDialog(
            onDismissRequest = { inspectedSeller = null },
            title = { Text("Seller: ${u.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Member ID: ${u.memberId} | Status: ${u.profileStatus}")
                    Text("Email: ${u.email} | Mobile: $sellerPhone")
                    Text("Plan: ${u.resolvedPlan().label} (${u.effectiveSubscriptionStatus().label})")
                }
            },
            confirmButton = { Button(onClick = { inspectedSeller = null }) { Text("Close") } }
        )
    }

    if (suspendTarget != null) {
        val ad = suspendTarget!!
        AlertDialog(
            onDismissRequest = { suspendTarget = null },
            title = { Text("Suspend '${ad.title}'?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This hides the advertisement without suspending the seller's account.")
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Suspension Reason (notifies seller)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reason.isNotBlank()) {
                            onUpdateStatus(ad, AdStatus.SUSPENDED, reason, "AD_SUSPEND")
                            suspendTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuspendedOrange)
                ) { Text("Suspend Ad") }
            },
            dismissButton = { TextButton(onClick = { suspendTarget = null }) { Text("Cancel") } }
        )
    }

    if (deleteTarget != null) {
        val ad = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete '${ad.title}'?") },
            text = { Text("The advertisement will no longer be publicly visible, while audit records are preserved.") },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateStatus(ad, AdStatus.DELETED, "Deleted by administrator", "AD_DELETE")
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDeletedRed)
                ) { Text("Confirm Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }

    if (editTarget != null) {
        val ad = editTarget!!
        var eTitle by remember { mutableStateOf(ad.title) }
        var ePrice by remember { mutableStateOf(ad.price.toInt().toString()) }
        var eCategory by remember { mutableStateOf(ad.category) }
        var eDesc by remember { mutableStateOf(ad.description) }
        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("Edit Advertisement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = eTitle, onValueChange = { eTitle = it }, label = { Text("Title") })
                    OutlinedTextField(value = ePrice, onValueChange = { ePrice = it }, label = { Text("Price (₹)") })
                    OutlinedTextField(value = eCategory, onValueChange = { eCategory = it }, label = { Text("Category") })
                    OutlinedTextField(value = eDesc, onValueChange = { eDesc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = ePrice.toDoubleOrNull() ?: ad.price
                    onEditAd(ad, eTitle, p, if (p > 0) "₹${p.toInt()}" else "Contact", eCategory, eDesc)
                    editTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text("Cancel") } }
        )
    }
}
