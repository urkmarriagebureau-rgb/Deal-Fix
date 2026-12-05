package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdModelType
import com.example.data.model.Advertisement
import com.example.data.model.BoostPlan
import com.example.data.model.CustomerComplaint
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceLocation
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentProductType
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.ProductCondition
import com.example.data.model.Review
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.data.model.UserType
import com.example.data.model.VerificationRequest
import com.example.data.model.WhatsAppDeliveryStatus
import com.example.data.repository.BharatMarketRepository
import com.example.ui.state.UiState
import com.example.ui.state.asUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MarketplaceViewModel(
    private val repository: BharatMarketRepository,
    val currentUserId: String
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeCurrentUserProfile(currentUserId)
            .asUiState("Unable to load your profile")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeAdsState: StateFlow<UiState<List<Advertisement>>> =
        repository.observeActiveAdvertisements()
            .asUiState("Unable to load marketplace listings")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myAdsState: StateFlow<UiState<List<Advertisement>>> =
        repository.observeMyAdvertisements(currentUserId)
            .asUiState("Unable to load your listings")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myTransactionsState: StateFlow<UiState<List<PaymentTransaction>>> =
        repository.observeMyTransactions(currentUserId)
            .asUiState("Unable to load payment history")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myVerificationsState: StateFlow<UiState<List<VerificationRequest>>> =
        repository.observeMyVerifications(currentUserId)
            .asUiState("Unable to load verification requests")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myComplaintsState: StateFlow<UiState<List<CustomerComplaint>>> =
        repository.observeMyComplaints(currentUserId)
            .asUiState("Unable to load support tickets")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val categoriesState: StateFlow<List<MarketplaceCategory>> =
        repository.observeCategories()
            .map { list -> list.ifEmpty { defaultFallbackCategories() } }
            .asUiState()
            .map { (it as? UiState.Success)?.data ?: defaultFallbackCategories() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), defaultFallbackCategories())

    val locationsState: StateFlow<List<MarketplaceLocation>> =
        repository.observeLocations()
            .map { list -> list.ifEmpty { defaultFallbackLocations() } }
            .asUiState()
            .map { (it as? UiState.Success)?.data ?: defaultFallbackLocations() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), defaultFallbackLocations())

    val platformConfig: StateFlow<PlatformConfig> =
        repository.observePlatformConfig()
            .asUiState()
            .map { (it as? UiState.Success)?.data ?: PlatformConfig() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    private val _selectedAdIdForReviews = MutableStateFlow<String?>(null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedAdReviews: StateFlow<List<Review>> =
        _selectedAdIdForReviews
            .flatMapLatest { adId ->
                if (adId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeReviews(adId)
                    .asUiState()
                    .map { (it as? UiState.Success)?.data ?: emptyList() }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun selectAdForReviews(adId: String?) {
        _selectedAdIdForReviews.value = adId
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun syncExpiryIfNeeded(profile: UserProfile) {
        viewModelScope.launch {
            repository.syncExpiredSubscriptionIfNeeded(profile)
        }
    }

    fun registerProfile(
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
        onComplete: (WhatsAppDeliveryStatus?) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.registerMemberProfile(
                displayName = displayName,
                email = email,
                emailOtpVerified = emailOtpVerified,
                mobileNumber = mobileNumber,
                mobileVerified = mobileVerified,
                whatsappConsent = whatsappConsent,
                userType = userType,
                state = state,
                district = district,
                city = city,
                locality = locality,
                businessName = businessName,
                businessAddress = businessAddress,
                photoUrl = photoUrl,
                platformConfig = platformConfig.value
            )
            _isBusy.value = false
            result.onSuccess { waStatus ->
                _actionMessage.value = when (waStatus) {
                    WhatsAppDeliveryStatus.SENT -> "Profile created! DEAL FIX WhatsApp welcome message sent."
                    WhatsAppDeliveryStatus.PENDING_CONFIG -> "Profile created! WhatsApp welcome queued (configure Cloud API token in Secrets to deliver)."
                    WhatsAppDeliveryStatus.FAILED -> "Profile created! WhatsApp welcome logged for retry in Admin Portal."
                    else -> "Profile created successfully!"
                }
                onComplete(waStatus)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Registration failed"
            }
        }
    }

    fun activateFreeTrial(profile: UserProfile) {
        val cfg = platformConfig.value
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.activateFreeTrial(profile, cfg)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Free trial activated for ${cfg.freeTrialDays} days! You can now add up to ${cfg.freeTrialMaxListings} listings."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Unable to start free trial"
            }
        }
    }

    fun publishAdvertisement(
        profile: UserProfile,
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
    ) {
        val cfg = platformConfig.value
        val existingTrialCount = (myAdsState.value as? UiState.Success)?.data
            ?.count { it.isFreeTrialListing } ?: 0
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.publishAdvertisement(
                profile = profile,
                modelType = modelType,
                condition = condition,
                title = title,
                description = description,
                category = category,
                price = price,
                priceLabel = priceLabel,
                imageUri = imageUri,
                state = state,
                district = district,
                city = city,
                locality = locality,
                businessAddress = businessAddress,
                validityDays = validityDays,
                platformConfig = cfg,
                existingTrialListingsCount = existingTrialCount
            )
            _isBusy.value = false
            result.onSuccess {
                val brand = cfg.effectiveBrandName()
                _actionMessage.value = "Advertisement published live on $brand for $validityDays days!"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Unable to publish advertisement"
            }
        }
    }

    fun purchasePlan(profile: UserProfile, plan: SubscriptionPlan, method: PaymentMethod) {
        val cfg = platformConfig.value
        val (amount, days) = when (plan) {
            SubscriptionPlan.STARTER -> cfg.starterPrice to cfg.starterDays.toInt()
            SubscriptionPlan.BASIC -> cfg.basicPrice to cfg.basicDays.toInt()
            SubscriptionPlan.PREMIUM -> cfg.premiumPrice to cfg.premiumDays.toInt()
            SubscriptionPlan.BUSINESS -> cfg.businessPrice to cfg.businessDays.toInt()
            SubscriptionPlan.NONE -> return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.purchaseSubscriptionPlan(
                profile = profile,
                plan = plan,
                amount = amount,
                days = days,
                paymentMethod = method,
                gatewayFeePercent = cfg.gatewayFeePercent
            )
            _isBusy.value = false
            result.onSuccess { tx ->
                _actionMessage.value = "${plan.label} membership activated! Receipt: ${tx.gatewayReference}"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Payment failed"
            }
        }
    }

    fun purchaseBoostOrFeatured(
        profile: UserProfile,
        ad: Advertisement,
        boostPlan: BoostPlan,
        makeFeatured: Boolean,
        method: PaymentMethod
    ) {
        val cfg = platformConfig.value
        val amount: Double
        val type: PaymentProductType
        val label: String
        if (makeFeatured) {
            type = when (ad.resolvedModelType()) {
                AdModelType.PRODUCT -> PaymentProductType.FEATURED_PRODUCT
                AdModelType.BUSINESS -> PaymentProductType.FEATURED_BUSINESS
                AdModelType.SERVICE -> PaymentProductType.FEATURED_SERVICE
            }
            amount = when (ad.resolvedModelType()) {
                AdModelType.PRODUCT -> cfg.featuredProductPrice
                AdModelType.BUSINESS -> cfg.featuredBusinessPrice
                AdModelType.SERVICE -> cfg.featuredServicePrice
            }
            label = type.label
        } else {
            type = PaymentProductType.BOOST
            amount = when (boostPlan) {
                BoostPlan.BOOST_3D -> cfg.boost3dPrice
                BoostPlan.BOOST_7D -> cfg.boost7dPrice
                BoostPlan.BOOST_15D -> cfg.boost15dPrice
                BoostPlan.BOOST_30D -> cfg.boost30dPrice
                BoostPlan.NONE -> return
            }
            label = boostPlan.label
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.purchaseAdUpgrade(
                profile = profile,
                ad = ad,
                productType = type,
                planName = label,
                amount = amount,
                boostPlan = boostPlan,
                makeFeatured = makeFeatured,
                paymentMethod = method,
                gatewayFeePercent = cfg.gatewayFeePercent
            )
            _isBusy.value = false
            result.onSuccess { tx ->
                _actionMessage.value = "$label applied! Ref: ${tx.gatewayReference}"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Upgrade failed"
            }
        }
    }

    fun applyBusinessVerification(
        profile: UserProfile,
        businessName: String,
        documentType: String,
        documentNumber: String,
        documentNotes: String,
        method: PaymentMethod
    ) {
        val cfg = platformConfig.value
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitBusinessVerification(
                profile = profile,
                businessName = businessName,
                documentType = documentType,
                documentNumber = documentNumber,
                documentNotes = documentNotes,
                feeAmount = cfg.verificationFeePrice,
                paymentMethod = method,
                gatewayFeePercent = cfg.gatewayFeePercent
            )
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Application submitted for admin document review. Badge is awarded only after verification."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Submission failed"
            }
        }
    }

    fun postReview(ad: Advertisement, reviewerName: String, rating: Int, comment: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addReview(ad, reviewerName, rating, comment)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Review published!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not add review"
            }
        }
    }

    fun submitComplaint(profile: UserProfile, subject: String, description: String, relatedAdId: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitComplaint(profile, subject, description, relatedAdId)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Support ticket submitted. Our team will respond shortly."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not submit ticket"
            }
        }
    }

    companion object {
        fun defaultFallbackCategories(): List<MarketplaceCategory> = listOf(
            // Products (OLX)
            "Vehicles", "Mobiles", "Electronics", "Furniture", "Properties", "Machinery", "Other Products"
        ).mapIndexed { i, n -> MarketplaceCategory(id = "p_$i", modelType = AdModelType.PRODUCT.name, name = n, active = true, sortOrder = i.toLong()) } +
            listOf(
                "Local Shops", "Dealers & Distributors", "Manufacturers", "Service Centres", "Professional Businesses", "Companies & Contractors"
            ).mapIndexed { i, n -> MarketplaceCategory(id = "b_$i", modelType = AdModelType.BUSINESS.name, name = n, active = true, sortOrder = i.toLong()) } +
            listOf(
                "Electricians", "Plumbers", "AC Technicians", "Refrigerator Technicians", "Washing Machine Technicians",
                "Mobile & Computer Repair", "Car & Bike Mechanics", "Civil Contractors", "Painters", "Carpenters",
                "Home Maintenance", "Industrial Maintenance"
            ).mapIndexed { i, n -> MarketplaceCategory(id = "s_$i", modelType = AdModelType.SERVICE.name, name = n, active = true, sortOrder = i.toLong()) }

        fun defaultFallbackLocations(): List<MarketplaceLocation> = listOf(
            MarketplaceLocation("l1", "Maharashtra", "Pune", "Pune", "Kothrud"),
            MarketplaceLocation("l2", "Maharashtra", "Mumbai Suburban", "Mumbai", "Andheri West"),
            MarketplaceLocation("l3", "Delhi", "New Delhi", "New Delhi", "Connaught Place"),
            MarketplaceLocation("l4", "Karnataka", "Bengaluru Urban", "Bengaluru", "Indiranagar"),
            MarketplaceLocation("l5", "Telangana", "Hyderabad", "Hyderabad", "Madhapur"),
            MarketplaceLocation("l6", "Tamil Nadu", "Chennai", "Chennai", "T. Nagar"),
            MarketplaceLocation("l7", "Gujarat", "Ahmedabad", "Ahmedabad", "Navrangpura"),
            MarketplaceLocation("l8", "Uttar Pradesh", "Lucknow", "Lucknow", "Gomti Nagar")
        )
    }
}
