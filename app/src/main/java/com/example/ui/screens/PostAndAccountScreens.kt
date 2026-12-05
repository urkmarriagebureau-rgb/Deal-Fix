package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.AdModelType
import com.example.data.model.Advertisement
import com.example.data.model.BoostPlan
import com.example.data.model.CustomerComplaint
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceLocation
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.ProductCondition
import com.example.data.model.ProfileStatus
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.data.model.VerificationRequest
import com.example.data.model.maskPhoneNumberForDisplay
import com.example.ui.components.AdStatusBadge
import com.example.ui.components.AppFooterWithAdminLink
import com.example.ui.components.ProfileStatusBadge
import com.example.ui.components.VerifiedBusinessBadge
import com.example.ui.components.rememberVoiceInputLauncher
import com.example.ui.state.UiState
import com.example.ui.theme.BharatSaffron
import com.example.ui.theme.BharatTeal
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusDeletedRed
import com.example.ui.theme.StatusSuspendedOrange
import com.example.ui.theme.StatusSuspendedOrangeBg
import com.example.ui.viewmodel.AiAssistantViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PostListingScreen(
    profile: UserProfile,
    platformConfig: PlatformConfig,
    existingTrialAdsCount: Int,
    categories: List<MarketplaceCategory>,
    locations: List<MarketplaceLocation>,
    isBusy: Boolean,
    aiAssistantViewModel: AiAssistantViewModel,
    onActivateFreeTrial: () -> Unit,
    onGoToPlans: () -> Unit,
    onPublishAd: (
        modelType: AdModelType,
        condition: ProductCondition,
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
        onSuccess: () -> Unit
    ) -> Unit,
    onSubmitSupportAppeal: (String, String) -> Unit
) {
    if (profile.resolvedProfileStatus() != ProfileStatus.ACTIVE) {
        var appealMessage by remember { mutableStateOf("") }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = StatusSuspendedOrangeBg), shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Block, contentDescription = null, tint = StatusSuspendedOrange)
                            Spacer(Modifier.width(8.dp))
                            Text("Account ${profile.profileStatus}", style = MaterialTheme.typography.titleLarge, color = StatusSuspendedOrange)
                        }
                        Text(
                            "You cannot publish advertisements while your profile is ${profile.profileStatus}.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (!profile.suspensionReason.isNullOrBlank()) {
                            Text("Reason: ${profile.suspensionReason}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                        OutlinedTextField(
                            value = appealMessage,
                            onValueChange = { appealMessage = it },
                            label = { Text("Contact Support / Appeal Reason") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (appealMessage.trim().length >= 5) {
                                    onSubmitSupportAppeal("Account Reactivation Request (${profile.memberId})", appealMessage)
                                    appealMessage = ""
                                }
                            }
                        ) { Text("Contact Support") }
                    }
                }
            }
        }
        return
    }

    var modelType by remember { mutableStateOf(AdModelType.PRODUCT) }
    var condition by remember { mutableStateOf(ProductCondition.USED) }
    val modelCategories = categories.filter { it.resolvedModelType() == modelType }
    val fallbackCategory = when (modelType) {
        AdModelType.PRODUCT -> "Electronics"
        AdModelType.BUSINESS -> "Local Shops"
        AdModelType.SERVICE -> "Electricians"
    }
    var selectedCategory by remember(modelType, modelCategories.size) {
        mutableStateOf(modelCategories.firstOrNull()?.name ?: fallbackCategory)
    }
    var title by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var state by remember { mutableStateOf(profile.state) }
    var district by remember { mutableStateOf(profile.district) }
    var city by remember { mutableStateOf(profile.city) }
    var locality by remember { mutableStateOf(profile.locality) }
    var businessAddress by remember { mutableStateOf(profile.businessAddress ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val now = System.currentTimeMillis()
    val hasPaidPlan = profile.hasValidPaidMembership(now)
    val trialActive = profile.isFreeTrialActive(now)
    val canStartTrial = profile.canStartFreeTrial(platformConfig, now)
    val maxTrialDays = platformConfig.freeTrialDays.coerceIn(1L, 365L)
    val durationOptions = remember(hasPaidPlan, maxTrialDays) {
        if (hasPaidPlan) {
            listOf(7L, 15L, 30L, 60L)
        } else {
            listOf(3L, 7L, 14L, maxTrialDays)
                .filter { it <= maxTrialDays }
                .distinct()
                .sorted()
                .ifEmpty { listOf(maxTrialDays) }
        }
    }
    var selectedValidityDays by remember(hasPaidPlan, maxTrialDays) {
        mutableStateOf(if (hasPaidPlan) 30L else maxTrialDays)
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }

    // Voice & AI Draft Layer
    var aiPrompt by remember { mutableStateOf("") }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    val aiDraft by aiAssistantViewModel.adDraftState.collectAsStateWithLifecycle()
    val isDrafting by aiAssistantViewModel.isDraftingAd.collectAsStateWithLifecycle()
    val draftError by aiAssistantViewModel.draftError.collectAsStateWithLifecycle()

    LaunchedEffect(aiDraft) {
        aiDraft?.let { draft ->
            modelType = draft.modelType
            condition = draft.condition
            title = draft.title
            if (draft.category.isNotBlank()) selectedCategory = draft.category
            if (draft.priceInr > 0) priceText = draft.priceInr.toInt().toString()
            description = draft.description
            aiAssistantViewModel.consumeAdDraft()
        }
    }

    val launchVoiceDraft = rememberVoiceInputLauncher(
        onSpeechResult = { spoken ->
            aiPrompt = spoken
            voiceStatus = null
            aiAssistantViewModel.draftAdFromPrompt(spoken, categories.map { it.name })
        },
        onVoiceUnavailable = { msg -> voiceStatus = msg }
    )

    // Zero-permission Android Photo Picker per Google Play Policy
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedPhotoUri = uri
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                "Publish on ${platformConfig.effectiveBrandName()}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Create a Product Classified, Business Listing, or Service Advertisement.", style = MaterialTheme.typography.bodyMedium)
        }

        // Free Trial / Membership Validity Time Period Option Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            hasPaidPlan -> "Paid Plan Active (${profile.resolvedPlan().label} • Valid till ${dateFmt.format(Date(profile.subscriptionExpiryMillis))})"
                            trialActive -> "Free Trial Active • $existingTrialAdsCount/${platformConfig.freeTrialMaxListings} listings used • Expires ${dateFmt.format(Date(profile.freeTrialExpiryMillis))}"
                            canStartTrial -> "Free Trial Available (${platformConfig.freeTrialDays} Days • Up to ${platformConfig.freeTrialMaxListings} Listings)"
                            else -> "Membership Plan Required to Add Listings"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (hasPaidPlan) {
                            "Choose listing validity period below. Your seller phone is visible to paid members within validity."
                        } else {
                            "Free trial lets you add listings for your selected time period. Seller phone numbers remain hidden until paid."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (hasPaidPlan || trialActive || canStartTrial) {
                        Text("Select Listing Time Period:", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            durationOptions.forEach { daysOpt ->
                                FilterChip(
                                    selected = selectedValidityDays == daysOpt,
                                    onClick = { selectedValidityDays = daysOpt },
                                    label = {
                                        Text(
                                            if (hasPaidPlan) "$daysOpt Days" else "Free Trial • $daysOpt Days"
                                        )
                                    },
                                    modifier = Modifier.testTag("listing_duration_chip_$daysOpt")
                                )
                            }
                        }
                        if (canStartTrial) {
                            OutlinedButton(
                                onClick = onActivateFreeTrial,
                                enabled = !isBusy,
                                modifier = Modifier.height(48.dp).testTag("post_activate_free_trial_button")
                            ) {
                                Text("Activate ${platformConfig.freeTrialDays}-Day Free Trial Now")
                            }
                        }
                    } else {
                        Button(
                            onClick = onGoToPlans,
                            modifier = Modifier.height(48.dp).testTag("post_upgrade_plan_button")
                        ) {
                            Text("View Membership Plans")
                        }
                    }
                }
            }
        }

        // Bento Voice & AI Draft Assistant Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Voice & AI Smart Fill", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Speak or describe what you are selling or offering and Gemini will auto-fill your listing fields.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            label = { Text("e.g. AC Repair service in Pune ₹499") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = launchVoiceDraft, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Mic, contentDescription = "Speak listing", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Button(
                        onClick = { aiAssistantViewModel.draftAdFromPrompt(aiPrompt, categories.map { it.name }) },
                        enabled = !isDrafting && aiPrompt.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (isDrafting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Drafting Listing...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Auto-Fill Form with Gemini AI")
                        }
                    }
                    AnimatedVisibility(visible = !voiceStatus.isNullOrBlank() || !draftError.isNullOrBlank()) {
                        Text(
                            text = draftError ?: voiceStatus.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdModelType.entries.forEach { m ->
                    FilterChip(
                        selected = modelType == m,
                        onClick = {
                            modelType = m
                            condition = if (m == AdModelType.PRODUCT) ProductCondition.USED else ProductCondition.NA
                        },
                        label = { Text(m.label) }
                    )
                }
            }
        }

        if (modelType == AdModelType.PRODUCT) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Condition:", style = MaterialTheme.typography.labelLarge)
                    FilterChip(selected = condition == ProductCondition.NEW, onClick = { condition = ProductCondition.NEW }, label = { Text("New") })
                    FilterChip(selected = condition == ProductCondition.USED, onClick = { condition = ProductCondition.USED }, label = { Text("Used") })
                }
            }
        }

        item {
            Text("Category", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                modelCategories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = cat.name },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Advertisement Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("post_ad_title_input")
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(if (modelType == AdModelType.SERVICE) "Starting Rate (₹)" else "Price / Starting Quote (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("post_ad_price_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description & Details") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("post_ad_desc_input")
                    )
                    if (modelType != AdModelType.PRODUCT) {
                        OutlinedTextField(
                            value = businessAddress,
                            onValueChange = { businessAddress = it },
                            label = { Text("Business Address / Service Area") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (pickedPhotoUri == null) "Add Photo" else "Change Photo")
                        }
                        if (pickedPhotoUri != null) {
                            AsyncImage(
                                model = pickedPhotoUri,
                                contentDescription = "Selected advertisement photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Listing Location", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = locality, onValueChange = { locality = it }, label = { Text("Locality") }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (!errorText.isNullOrBlank()) {
            item { Text(errorText!!, color = MaterialTheme.colorScheme.error) }
        }

        item {
            Button(
                onClick = {
                    val priceVal = priceText.toDoubleOrNull() ?: 0.0
                    when {
                        title.trim().length < 3 -> errorText = "Title must be at least 3 characters."
                        description.trim().length < 5 -> errorText = "Description must be at least 5 characters."
                        state.isBlank() || district.isBlank() || city.isBlank() || locality.isBlank() ->
                            errorText = "Please enter State, District, City, and Locality."
                        else -> {
                            errorText = null
                            val priceLabel = if (priceVal > 0) "₹${priceVal.toInt()}" else "Contact for Price"
                            onPublishAd(
                                modelType,
                                condition,
                                title,
                                description,
                                selectedCategory,
                                priceVal,
                                priceLabel,
                                pickedPhotoUri?.toString(),
                                state,
                                district,
                                city,
                                locality,
                                businessAddress.takeIf { it.isNotBlank() },
                                selectedValidityDays
                            ) {
                                title = ""; priceText = ""; description = ""; pickedPhotoUri = null
                            }
                        }
                    }
                },
                enabled = !isBusy && (hasPaidPlan || trialActive || canStartTrial),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("publish_ad_button")
            ) {
                Text(
                    when {
                        hasPaidPlan -> "Publish Listing ($selectedValidityDays Days)"
                        trialActive || canStartTrial -> "Publish Free Trial Listing ($selectedValidityDays Days)"
                        else -> "Membership Required"
                    }
                )
            }
        }
    }
}

@Composable
fun AccountPlansScreen(
    profile: UserProfile,
    myAdsState: UiState<List<Advertisement>>,
    myTransactionsState: UiState<List<PaymentTransaction>>,
    myVerificationsState: UiState<List<VerificationRequest>>,
    myComplaintsState: UiState<List<CustomerComplaint>>,
    platformConfig: PlatformConfig,
    isBusy: Boolean,
    isDarkMode: Boolean,
    voiceReadoutEnabled: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleVoiceReadout: (Boolean) -> Unit,
    onActivateFreeTrial: () -> Unit,
    onPurchasePlan: (SubscriptionPlan, PaymentMethod) -> Unit,
    onPurchaseAdUpgrade: (Advertisement, BoostPlan, Boolean, PaymentMethod) -> Unit,
    onApplyVerification: (String, String, String, String, PaymentMethod) -> Unit,
    onSubmitComplaint: (String, String, String?) -> Unit,
    onOpenAdminLogin: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedMethod by remember { mutableStateOf(PaymentMethod.UPI) }
    var docType by remember { mutableStateOf("GST") }
    var docNumber by remember { mutableStateOf("") }
    var docNotes by remember { mutableStateOf("") }
    var supportSubject by remember { mutableStateOf("") }
    var supportDesc by remember { mutableStateOf("") }
    var receiptTx by remember { mutableStateOf<PaymentTransaction?>(null) }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    val effSubStatus = profile.effectiveSubscriptionStatus()

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(profile.displayName, style = MaterialTheme.typography.headlineMedium)
                            Text("Member ID: ${profile.memberId} • ${profile.resolvedUserType().label}", style = MaterialTheme.typography.labelSmall)
                        }
                        ProfileStatusBadge(status = profile.resolvedProfileStatus())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (profile.businessVerified) VerifiedBusinessBadge()
                        Text("${profile.city}, ${profile.state}", style = MaterialTheme.typography.bodyMedium)
                    }
                    HorizontalDivider()
                    val paidValid = profile.hasValidPaidMembership()
                    Text(
                        text = "Subscription: ${profile.resolvedPlan().label} (${effSubStatus.label})" +
                            if (profile.subscriptionExpiryMillis > 0L) " • Valid till ${dateFmt.format(Date(profile.subscriptionExpiryMillis))}" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (effSubStatus.name == "EXPIRED") StatusDeletedRed else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (paidValid) {
                            "Profile Phone: ${profile.mobileNumber} (Unlocked during validity till ${dateFmt.format(Date(profile.subscriptionExpiryMillis))})"
                        } else {
                            "Profile Phone: ${maskPhoneNumberForDisplay(profile.mobileNumber)} • Paid & within validity only"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (paidValid) StatusActiveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("account_phone_privacy_text")
                    )
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        if (platformConfig.freeTrialEnabled || profile.freeTrialUsed) {
            item {
                val now = System.currentTimeMillis()
                val trialActive = profile.isFreeTrialActive(now)
                val myTrialCount = ((myAdsState as? UiState.Success)?.data ?: emptyList()).count { it.isFreeTrialListing }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Free Trial Listing Access", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = when {
                                profile.hasValidPaidMembership(now) -> "You have an active paid membership (${profile.resolvedPlan().label})."
                                trialActive -> "Active until ${dateFmt.format(Date(profile.freeTrialExpiryMillis))} • $myTrialCount/${platformConfig.freeTrialMaxListings} trial listings used."
                                profile.canStartFreeTrial(platformConfig, now) ->
                                    "Try adding up to ${platformConfig.freeTrialMaxListings} listings free for ${platformConfig.freeTrialDays} days. (Contact phone numbers remain hidden without a paid plan.)"
                                else -> "Your free trial has ended. Activate a paid plan below to post more listings and unlock phone numbers."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (profile.canStartFreeTrial(platformConfig, now)) {
                            Button(
                                onClick = onActivateFreeTrial,
                                enabled = !isBusy,
                                modifier = Modifier.height(48.dp).testTag("account_activate_free_trial_button")
                            ) {
                                Text("Activate ${platformConfig.freeTrialDays}-Day Free Trial")
                            }
                        }
                    }
                }
            }
        }

        // Personalization & Accessibility Bento Block
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Personalization & Voice Controls", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark Mode Theme", style = MaterialTheme.typography.bodyLarge)
                            Text("High-contrast obsidian surfaces", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = isDarkMode, onCheckedChange = { onToggleDarkMode() })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice AI Spoken Replies", style = MaterialTheme.typography.bodyLarge)
                            Text("Read concierge answers aloud automatically", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = voiceReadoutEnabled, onCheckedChange = onToggleVoiceReadout)
                    }
                }
            }
        }

        // Payment Method + 2x2 Bento Membership Pricing Grid
        item {
            Text("Membership Plans", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(method.label) }
                    )
                }
            }
        }

        val planRows = listOf(
            Triple(SubscriptionPlan.STARTER, platformConfig.starterPrice, platformConfig.starterDays.toInt()),
            Triple(SubscriptionPlan.BASIC, platformConfig.basicPrice, platformConfig.basicDays.toInt()),
            Triple(SubscriptionPlan.PREMIUM, platformConfig.premiumPrice, platformConfig.premiumDays.toInt()),
            Triple(SubscriptionPlan.BUSINESS, platformConfig.businessPrice, platformConfig.businessDays.toInt())
        ).chunked(2)

        items(planRows) { rowPlans ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowPlans.forEach { (plan, price, days) ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${plan.label} Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("₹${price.toInt()}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
                            Text("$days Days Validity", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = { onPurchasePlan(plan, selectedMethod) },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("buy_plan_${plan.name.lowercase()}")
                            ) { Text("Activate") }
                        }
                    }
                }
            }
        }

        item {
            Text("My Listings & Boost / Featured Upgrades", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
        val myAds = (myAdsState as? UiState.Success)?.data ?: emptyList()
        if (myAds.isEmpty()) {
            item { Text("No listings posted yet.", style = MaterialTheme.typography.bodyMedium) }
        } else {
            items(myAds, key = { "my_${it.id}" }) { ad ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ad.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            AdStatusBadge(ad.resolvedStatus())
                        }
                        Text("${ad.priceLabel} • ${ad.category} • Boost: ${ad.resolvedBoostPlan().label}", style = MaterialTheme.typography.bodyMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!ad.featured) {
                                OutlinedButton(onClick = { onPurchaseAdUpgrade(ad, BoostPlan.NONE, true, selectedMethod) }, enabled = !isBusy) {
                                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Feature Ad")
                                }
                            }
                            listOf(
                                BoostPlan.BOOST_3D to platformConfig.boost3dPrice,
                                BoostPlan.BOOST_7D to platformConfig.boost7dPrice,
                                BoostPlan.BOOST_15D to platformConfig.boost15dPrice,
                                BoostPlan.BOOST_30D to platformConfig.boost30dPrice
                            ).forEach { (bp, amt) ->
                                OutlinedButton(onClick = { onPurchaseAdUpgrade(ad, bp, false, selectedMethod) }, enabled = !isBusy) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("${bp.days}d ₹${amt.toInt()}")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Verified Business Badge Application", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Fee: ₹${platformConfig.verificationFeePrice.toInt()}. Badge is issued strictly after manual document verification by Super Admin.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("GST", "UDYAM", "PAN", "SHOP_ACT").forEach { dt ->
                            FilterChip(selected = docType == dt, onClick = { docType = dt }, label = { Text(dt) })
                        }
                    }
                    OutlinedTextField(value = docNumber, onValueChange = { docNumber = it }, label = { Text("Registration / Document Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = docNotes, onValueChange = { docNotes = it }, label = { Text("Document Details & Remarks") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (docNumber.trim().length >= 4) {
                                onApplyVerification(profile.businessName ?: profile.displayName, docType, docNumber, docNotes, selectedMethod)
                                docNumber = ""; docNotes = ""
                            }
                        },
                        enabled = !isBusy && !profile.businessVerified,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (profile.businessVerified) "Already Verified" else "Pay ₹${platformConfig.verificationFeePrice.toInt()} & Submit")
                    }
                    val verReqs = (myVerificationsState as? UiState.Success)?.data ?: emptyList()
                    verReqs.forEach { vr ->
                        Text("Application (${vr.documentType} ${vr.documentNumber}): ${vr.resolvedStatus().label}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item {
            Text("My Payment History & Receipts", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
        val myTx = (myTransactionsState as? UiState.Success)?.data ?: emptyList()
        items(myTx, key = { "tx_${it.id}" }) { tx ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.planName} • ₹${tx.amount.toInt()}", style = MaterialTheme.typography.titleMedium)
                        Text("${tx.paymentMethod} • ${tx.gatewayReference} • ${tx.paymentStatus}", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = { receiptTx = tx }) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Receipt", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Receipt")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Support & Complaints", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(value = supportSubject, onValueChange = { supportSubject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportDesc, onValueChange = { supportDesc = it }, label = { Text("Describe your issue") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (supportSubject.trim().length >= 3 && supportDesc.trim().length >= 5) {
                                onSubmitComplaint(supportSubject, supportDesc, null)
                                supportSubject = ""; supportDesc = ""
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.height(48.dp)
                    ) { Text("Submit Ticket") }
                    val comps = (myComplaintsState as? UiState.Success)?.data ?: emptyList()
                    comps.forEach { c ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("${c.subject} [${c.status}]", style = MaterialTheme.typography.labelLarge)
                                if (!c.adminReply.isNullOrBlank()) Text("Admin: ${c.adminReply}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        item {
            AppFooterWithAdminLink(
                onOpenAdminLogin = onOpenAdminLogin,
                brandName = platformConfig.effectiveBrandName(),
                brandLogoUri = platformConfig.brandLogoUri
            )
        }
    }

    if (receiptTx != null) {
        val tx = receiptTx!!
        AlertDialog(
            onDismissRequest = { receiptTx = null },
            title = { Text("Digital Payment Receipt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(platformConfig.effectiveBrandName(), fontWeight = FontWeight.Bold)
                    Text("Transaction ID: ${tx.id}")
                    Text("Gateway Ref: ${tx.gatewayReference}")
                    Text("Member: ${tx.memberName} (${tx.memberId})")
                    Text("Item: ${tx.planName} (${tx.productType})")
                    Text("Amount: ₹${tx.amount}")
                    Text("Gateway Fee: ₹${tx.gatewayCharges}")
                    Text("Method: ${tx.paymentMethod} via ${tx.paymentGateway}")
                    Text("Status: ${tx.paymentStatus} | Refund: ${tx.refundStatus}")
                }
            },
            confirmButton = { Button(onClick = { receiptTx = null }) { Text("Close") } }
        )
    }
}
