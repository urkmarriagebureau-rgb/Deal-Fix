package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.configureAppCheck
import com.example.data.model.AdModelType
import com.example.data.model.Advertisement
import com.example.data.model.UserProfile
import com.example.data.preferences.ThemePreferences
import com.example.data.repository.AdminRepository
import com.example.data.repository.AuthHelper
import com.example.data.repository.BharatMarketRepository
import com.example.ui.components.AiAssistantBottomSheet
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.MarketplaceHomeScreen
import com.example.ui.screens.MemberRegistrationScreen
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.admin.AdminLoginGateScreen
import com.example.ui.state.UiState
import com.example.ui.theme.DealFixTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.MarketplaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_MARKETPLACE = "marketplace"
const val ROUTE_ADMIN_LOGIN = "admin/login"
const val ROUTE_ADMIN_DASHBOARD = "admin/dashboard"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Step 1: Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val themePrefs = remember { ThemePreferences(applicationContext) }
            val storedDarkMode by themePrefs.isDarkModeFlow.collectAsStateWithLifecycle(initialValue = null)
            val voiceReadout by themePrefs.voiceReadoutFlow.collectAsStateWithLifecycle(initialValue = false)
            val cachedBrandName by themePrefs.cachedBrandNameFlow.collectAsStateWithLifecycle(initialValue = "DEAL FIX")
            val cachedBrandLogoUri by themePrefs.cachedBrandLogoUriFlow.collectAsStateWithLifecycle(initialValue = "")
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = storedDarkMode ?: systemDark
            val scope = rememberCoroutineScope()

            DealFixTheme(darkTheme = effectiveDark) {
                DealFixRootApp(
                    themePrefs = themePrefs,
                    isDarkMode = effectiveDark,
                    voiceReadoutEnabled = voiceReadout,
                    cachedBrandName = cachedBrandName,
                    cachedBrandLogoUri = cachedBrandLogoUri,
                    onToggleDarkMode = {
                        scope.launch { themePrefs.setDarkMode(!effectiveDark) }
                    },
                    onToggleVoiceReadout = { enabled ->
                        scope.launch { themePrefs.setVoiceReadout(enabled) }
                    }
                )
            }
        }
    }
}

@Composable
fun DealFixRootApp(
    themePrefs: ThemePreferences,
    isDarkMode: Boolean,
    voiceReadoutEnabled: Boolean,
    cachedBrandName: String,
    cachedBrandLogoUri: String,
    onToggleDarkMode: () -> Unit,
    onToggleVoiceReadout: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val navController = rememberNavController()
    val currentUser by AuthHelper.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val aiAssistantVm: AiAssistantViewModel = viewModel()

    var showAiSheet by remember { mutableStateOf(false) }
    var aiSheetPrompt by remember { mutableStateOf<String?>(null) }
    var aiSheetModel by remember { mutableStateOf<AdModelType?>(null) }
    var aiContextProfile by remember { mutableStateOf<UserProfile?>(null) }
    var aiContextAds by remember { mutableStateOf<List<Advertisement>>(emptyList()) }

    LaunchedEffect(Unit) {
        AuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    NavHost(navController = navController, startDestination = ROUTE_MARKETPLACE) {
        composable(ROUTE_MARKETPLACE) {
            val user = currentUser
            if (user == null) {
                AuthLandingScreen(
                    isDarkMode = isDarkMode,
                    brandName = cachedBrandName,
                    brandLogoUri = cachedBrandLogoUri,
                    onToggleDarkMode = onToggleDarkMode,
                    onOpenAiAssistant = { initialPrompt ->
                        aiContextProfile = null
                        aiContextAds = emptyList()
                        aiSheetModel = null
                        aiSheetPrompt = initialPrompt
                        showAiSheet = true
                    },
                    onAuthSuccess = {},
                    onOpenAdminLogin = { navController.navigate(ROUTE_ADMIN_LOGIN) }
                )
            } else {
                key(user.uid) {
                    val marketplaceVm: MarketplaceViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                MarketplaceViewModel(BharatMarketRepository(db), user.uid)
                            }
                        }
                    )
                    AuthenticatedMarketplaceShell(
                        viewModel = marketplaceVm,
                        aiAssistantVm = aiAssistantVm,
                        themePrefs = themePrefs,
                        googleEmail = user.email.orEmpty(),
                        googleName = user.displayName.orEmpty(),
                        googlePhotoUrl = user.photoUrl?.toString(),
                        isDarkMode = isDarkMode,
                        voiceReadoutEnabled = voiceReadoutEnabled,
                        onToggleDarkMode = onToggleDarkMode,
                        onToggleVoiceReadout = onToggleVoiceReadout,
                        onOpenAiAssistant = { profile, ads, model, initialPrompt ->
                            aiContextProfile = profile
                            aiContextAds = ads
                            aiSheetModel = model
                            aiSheetPrompt = initialPrompt
                            showAiSheet = true
                        },
                        onOpenAdminLogin = { navController.navigate(ROUTE_ADMIN_LOGIN) },
                        onSignOut = { AuthHelper.signOut(credentialManager, scope) }
                    )
                }
            }
        }

        composable(ROUTE_ADMIN_LOGIN) {
            AdminLoginGateScreen(
                currentUser = currentUser,
                onAuthorizedAdminReady = {
                    navController.navigate(ROUTE_ADMIN_DASHBOARD) {
                        popUpTo(ROUTE_ADMIN_LOGIN) { inclusive = true }
                    }
                },
                onBackToMarketplace = {
                    navController.popBackStack(ROUTE_MARKETPLACE, inclusive = false)
                },
                onSignOutCurrent = {
                    AuthHelper.signOut(credentialManager, scope)
                }
            )
        }

        composable(ROUTE_ADMIN_DASHBOARD) {
            val user = currentUser
            if (!AuthHelper.isAuthorizedAdmin(user)) {
                LaunchedEffect(Unit) {
                    navController.navigate(ROUTE_ADMIN_LOGIN) {
                        popUpTo(ROUTE_ADMIN_DASHBOARD) { inclusive = true }
                    }
                }
            } else {
                key("admin_${user!!.uid}") {
                    val adminVm: AdminViewModel = viewModel(
                        key = "admin_${user.uid}",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                AdminViewModel(AdminRepository(db), user.uid)
                            }
                        }
                    )
                    val adminConfig by adminVm.platformConfig.collectAsStateWithLifecycle()
                    LaunchedEffect(adminConfig.brandName, adminConfig.brandLogoUri) {
                        themePrefs.cacheBranding(adminConfig.effectiveBrandName(), adminConfig.brandLogoUri)
                    }
                    AdminDashboardScreen(
                        viewModel = adminVm,
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = onToggleDarkMode,
                        onLogoutToMarketplace = {
                            AuthHelper.signOut(credentialManager, scope) {
                                navController.navigate(ROUTE_MARKETPLACE) {
                                    popUpTo(ROUTE_MARKETPLACE) { inclusive = true }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAiSheet) {
        AiAssistantBottomSheet(
            viewModel = aiAssistantVm,
            profile = aiContextProfile,
            activeAds = aiContextAds,
            activeModel = aiSheetModel,
            initialPrompt = aiSheetPrompt,
            voiceReadoutEnabled = voiceReadoutEnabled,
            onToggleVoiceReadout = onToggleVoiceReadout,
            onDismiss = {
                showAiSheet = false
                aiSheetPrompt = null
            }
        )
    }
}

@Composable
private fun AuthenticatedMarketplaceShell(
    viewModel: MarketplaceViewModel,
    aiAssistantVm: AiAssistantViewModel,
    themePrefs: ThemePreferences,
    googleEmail: String,
    googleName: String,
    googlePhotoUrl: String?,
    isDarkMode: Boolean,
    voiceReadoutEnabled: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleVoiceReadout: (Boolean) -> Unit,
    onOpenAiAssistant: (UserProfile, List<Advertisement>, AdModelType?, String?) -> Unit,
    onOpenAdminLogin: () -> Unit,
    onSignOut: () -> Unit
) {
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val activeAdsState by viewModel.activeAdsState.collectAsStateWithLifecycle()
    val myAdsState by viewModel.myAdsState.collectAsStateWithLifecycle()
    val myTransactionsState by viewModel.myTransactionsState.collectAsStateWithLifecycle()
    val myVerificationsState by viewModel.myVerificationsState.collectAsStateWithLifecycle()
    val myComplaintsState by viewModel.myComplaintsState.collectAsStateWithLifecycle()
    val categories by viewModel.categoriesState.collectAsStateWithLifecycle()
    val locations by viewModel.locationsState.collectAsStateWithLifecycle()
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val selectedAdReviews by viewModel.selectedAdReviews.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(platformConfig.brandName, platformConfig.brandLogoUri) {
        themePrefs.cacheBranding(platformConfig.effectiveBrandName(), platformConfig.brandLogoUri)
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = onSignOut) { Text("Sign Out & Retry") }
                }
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                MemberRegistrationScreen(
                    googleEmail = googleEmail,
                    googleDisplayName = googleName,
                    googlePhotoUrl = googlePhotoUrl,
                    locations = locations,
                    isBusy = isBusy,
                    onRegisterSubmit = { name, email, emailOk, mobile, mobileOk, consent, type, st, dist, cty, loc, bName, bAddr ->
                        viewModel.registerProfile(
                            displayName = name,
                            email = email,
                            emailOtpVerified = emailOk,
                            mobileNumber = mobile,
                            mobileVerified = mobileOk,
                            whatsappConsent = consent,
                            userType = type,
                            state = st,
                            district = dist,
                            city = cty,
                            locality = loc,
                            businessName = bName,
                            businessAddress = bAddr,
                            photoUrl = googlePhotoUrl,
                            onComplete = {}
                        )
                    },
                    onSignOut = onSignOut
                )
            } else {
                LaunchedEffect(profile.id, profile.subscriptionExpiryMillis) {
                    viewModel.syncExpiryIfNeeded(profile)
                }
                val liveAds = (activeAdsState as? UiState.Success)?.data ?: emptyList()
                MarketplaceHomeScreen(
                    profile = profile,
                    activeAdsState = activeAdsState,
                    myAdsState = myAdsState,
                    myTransactionsState = myTransactionsState,
                    myVerificationsState = myVerificationsState,
                    myComplaintsState = myComplaintsState,
                    categories = categories,
                    locations = locations,
                    platformConfig = platformConfig,
                    selectedAdReviews = selectedAdReviews,
                    actionMessage = actionMessage,
                    isBusy = isBusy,
                    isDarkMode = isDarkMode,
                    voiceReadoutEnabled = voiceReadoutEnabled,
                    aiAssistantViewModel = aiAssistantVm,
                    onToggleDarkMode = onToggleDarkMode,
                    onToggleVoiceReadout = onToggleVoiceReadout,
                    onOpenAiAssistant = { model, initialPrompt ->
                        onOpenAiAssistant(profile, liveAds, model, initialPrompt)
                    },
                    onClearMessage = viewModel::clearMessage,
                    onSelectAdForReviews = viewModel::selectAdForReviews,
                    onPublishAd = { model, cond, title, desc, cat, price, priceLabel, img, st, dist, cty, loc, bAddr, validityDays, onDone ->
                        viewModel.publishAdvertisement(profile, model, cond, title, desc, cat, price, priceLabel, img, st, dist, cty, loc, bAddr, validityDays, onDone)
                    },
                    onActivateFreeTrial = { viewModel.activateFreeTrial(profile) },
                    onPurchasePlan = { plan, method -> viewModel.purchasePlan(profile, plan, method) },
                    onPurchaseAdUpgrade = { ad, boost, feat, method -> viewModel.purchaseBoostOrFeatured(profile, ad, boost, feat, method) },
                    onApplyVerification = { bName, docType, docNum, docNotes, method ->
                        viewModel.applyBusinessVerification(profile, bName, docType, docNum, docNotes, method)
                    },
                    onPostReview = viewModel::postReview,
                    onSubmitComplaint = { subj, desc, adId -> viewModel.submitComplaint(profile, subj, desc, adId) },
                    onOpenAdminLogin = onOpenAdminLogin,
                    onSignOut = onSignOut
                )
            }
        }
    }
}
