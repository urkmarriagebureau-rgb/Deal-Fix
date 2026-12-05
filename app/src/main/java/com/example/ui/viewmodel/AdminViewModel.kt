package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdModelType
import com.example.data.model.AdStatus
import com.example.data.model.AdminActivityLog
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AdminSection
import com.example.data.model.Advertisement
import com.example.data.model.ComplaintStatus
import com.example.data.model.CustomerComplaint
import com.example.data.model.DateFilterPreset
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceLocation
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.RevenueAnalyticsEngine
import com.example.data.model.UserProfile
import com.example.data.model.VerificationRequest
import com.example.data.model.WhatsAppLog
import com.example.data.repository.AdminRepository
import com.example.ui.state.UiState
import com.example.ui.state.asUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: AdminRepository,
    val adminUid: String
) : ViewModel() {

    private val _selectedSection = MutableStateFlow(AdminSection.DASHBOARD)
    val selectedSection: StateFlow<AdminSection> = _selectedSection.asStateFlow()

    private val _datePreset = MutableStateFlow(DateFilterPreset.ALL_TIME)
    val datePreset: StateFlow<DateFilterPreset> = _datePreset.asStateFlow()

    private val _customStartMillis = MutableStateFlow<Long?>(null)
    private val _customEndMillis = MutableStateFlow<Long?>(null)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val allUsersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeAllUsers().asUiState("Failed to load users")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allAdsState: StateFlow<UiState<List<Advertisement>>> =
        repository.observeAllAdvertisements().asUiState("Failed to load ads")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allTransactionsState: StateFlow<UiState<List<PaymentTransaction>>> =
        repository.observeAllTransactions().asUiState("Failed to load transactions")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val verificationsState: StateFlow<UiState<List<VerificationRequest>>> =
        repository.observeAllVerifications().asUiState("Failed to load verifications")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val whatsappLogsState: StateFlow<UiState<List<WhatsAppLog>>> =
        repository.observeAllWhatsAppLogs().asUiState("Failed to load WhatsApp logs")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val categoriesState: StateFlow<UiState<List<MarketplaceCategory>>> =
        repository.observeAllCategories().asUiState("Failed to load categories")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val locationsState: StateFlow<UiState<List<MarketplaceLocation>>> =
        repository.observeAllLocations().asUiState("Failed to load locations")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val complaintsState: StateFlow<UiState<List<CustomerComplaint>>> =
        repository.observeAllComplaints().asUiState("Failed to load complaints")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminLogsState: StateFlow<UiState<List<AdminActivityLog>>> =
        repository.observeAdminLogs().asUiState("Failed to load activity logs")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val platformConfig: StateFlow<PlatformConfig> =
        repository.observePlatformConfig().asUiState()
            .map { (it as? UiState.Success)?.data ?: PlatformConfig() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    val dashboardStats: StateFlow<AdminDashboardStats> = combine(
        allUsersState,
        allAdsState,
        allTransactionsState,
        _datePreset,
        _customStartMillis,
        _customEndMillis
    ) { values ->
        val users = (values[0] as? UiState.Success<List<UserProfile>>)?.data ?: emptyList()
        val ads = (values[1] as? UiState.Success<List<Advertisement>>)?.data ?: emptyList()
        val tx = (values[2] as? UiState.Success<List<PaymentTransaction>>)?.data ?: emptyList()
        val preset = values[3] as DateFilterPreset
        val customStart = values[4] as Long?
        val customEnd = values[5] as Long?
        RevenueAnalyticsEngine.computeStats(users, ads, tx, preset, customStart, customEnd)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardStats())

    init {
        viewModelScope.launch {
            repository.seedCatalogMetadataIfEmpty()
            repository.logAdminSessionEvent("ADMIN_LOGIN", "Super Admin entered portal")
        }
    }

    fun selectSection(section: AdminSection) {
        _selectedSection.value = section
    }

    fun selectDatePreset(preset: DateFilterPreset, customStart: Long? = null, customEnd: Long? = null) {
        _datePreset.value = preset
        _customStartMillis.value = customStart
        _customEndMillis.value = customEnd
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun logLogoutAndComplete(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            repository.logAdminSessionEvent("ADMIN_LOGOUT", "Super Admin signed out")
            onLoggedOut()
        }
    }

    fun activateProfile(profile: UserProfile, reason: String) {
        viewModelScope.launch {
            repository.activateProfile(profile, reason)
                .onSuccess { _actionMessage.value = "${profile.displayName} activated." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun suspendProfile(profile: UserProfile, reason: String) {
        val ads = (allAdsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            repository.suspendProfile(profile, reason, ads)
                .onSuccess { _actionMessage.value = "${profile.displayName} suspended and active listings disabled." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun deleteProfile(profile: UserProfile, reason: String) {
        val ads = (allAdsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            repository.deleteAndAnonymizeProfile(profile, reason, ads)
                .onSuccess { _actionMessage.value = "${profile.memberId} anonymized & deleted; financial records retained." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun updateAdStatus(ad: Advertisement, newStatus: AdStatus, reason: String, actionName: String) {
        viewModelScope.launch {
            repository.updateAdvertisementStatus(ad, newStatus, reason, actionName)
                .onSuccess { _actionMessage.value = "Ad '${ad.title}' updated to ${newStatus.name}." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun setAdFeatured(ad: Advertisement, featured: Boolean, reason: String) {
        viewModelScope.launch {
            repository.setAdvertisementFeatured(ad, featured, reason)
                .onSuccess { _actionMessage.value = if (featured) "Ad marked Featured." else "Featured status removed." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun editAd(ad: Advertisement, title: String, price: Double, priceLabel: String, category: String, description: String) {
        viewModelScope.launch {
            repository.editAdvertisement(ad, title, price, priceLabel, category, description)
                .onSuccess { _actionMessage.value = "Advertisement updated." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun approveRefund(tx: PaymentTransaction, refundAmount: Double, reason: String) {
        viewModelScope.launch {
            repository.approveRefund(tx, refundAmount, reason)
                .onSuccess { _actionMessage.value = "Refund of ₹$refundAmount processed." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun reviewVerification(req: VerificationRequest, approve: Boolean, notes: String) {
        val ads = (allAdsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            repository.reviewVerification(req, approve, notes, ads)
                .onSuccess { _actionMessage.value = if (approve) "Business verified badge approved." else "Verification rejected." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun saveConfig(config: PlatformConfig, action: String, reason: String) {
        viewModelScope.launch {
            repository.savePlatformConfig(config, action, reason)
                .onSuccess { _actionMessage.value = "Configuration saved & logged." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun retryWhatsApp(log: WhatsAppLog) {
        viewModelScope.launch {
            repository.retryWhatsAppLog(log, platformConfig.value)
                .onSuccess { st -> _actionMessage.value = "WhatsApp retry result: ${st.label}" }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun addCategory(modelType: AdModelType, name: String) {
        viewModelScope.launch {
            repository.addCategory(modelType, name)
                .onSuccess { _actionMessage.value = "Category '$name' added." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun toggleCategory(cat: MarketplaceCategory) {
        viewModelScope.launch {
            repository.toggleCategory(cat)
                .onSuccess { _actionMessage.value = "Updated ${cat.name}." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun addLocation(state: String, district: String, city: String, locality: String) {
        viewModelScope.launch {
            repository.addLocation(state, district, city, locality)
                .onSuccess { _actionMessage.value = "Location added: $locality, $city." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun toggleLocation(loc: MarketplaceLocation) {
        viewModelScope.launch {
            repository.toggleLocation(loc)
                .onSuccess { _actionMessage.value = "Updated ${loc.city}." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun resolveComplaint(complaint: CustomerComplaint, status: ComplaintStatus, reply: String) {
        viewModelScope.launch {
            repository.resolveComplaint(complaint, status, reply)
                .onSuccess { _actionMessage.value = "Ticket updated to ${status.label}." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }
}
