package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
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
import com.example.data.model.Review
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.data.model.VerificationRequest
import com.example.data.model.maskPhoneNumberForDisplay
import com.example.ui.components.AppFooterWithAdminLink
import com.example.ui.components.BrandLogoAvatar
import com.example.ui.components.FeaturedBadge
import com.example.ui.components.ProfileStatusBadge
import com.example.ui.components.VerifiedBusinessBadge
import com.example.ui.components.rememberVoiceInputLauncher
import com.example.ui.state.UiState
import com.example.ui.theme.BharatGold
import com.example.ui.theme.BharatSaffron
import com.example.ui.theme.BharatTealDark
import com.example.ui.viewmodel.AiAssistantViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MainTab(val label: String) {
    PRODUCTS("Products"),
    BUSINESSES("Directory"),
    SERVICES("Services"),
    POST_AD("Post Ad"),
    ACCOUNT("Account")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketplaceHomeScreen(
    profile: UserProfile,
    activeAdsState: UiState<List<Advertisement>>,
    myAdsState: UiState<List<Advertisement>>,
    myTransactionsState: UiState<List<PaymentTransaction>>,
    myVerificationsState: UiState<List<VerificationRequest>>,
    myComplaintsState: UiState<List<CustomerComplaint>>,
    categories: List<MarketplaceCategory>,
    locations: List<MarketplaceLocation>,
    platformConfig: PlatformConfig,
    selectedAdReviews: List<Review>,
    actionMessage: String?,
    isBusy: Boolean,
    isDarkMode: Boolean,
    voiceReadoutEnabled: Boolean,
    aiAssistantViewModel: AiAssistantViewModel,
    onToggleDarkMode: () -> Unit,
    onToggleVoiceReadout: (Boolean) -> Unit,
    onOpenAiAssistant: (AdModelType?, String?) -> Unit,
    onClearMessage: () -> Unit,
    onSelectAdForReviews: (String?) -> Unit,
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
    onActivateFreeTrial: () -> Unit,
    onPurchasePlan: (SubscriptionPlan, PaymentMethod) -> Unit,
    onPurchaseAdUpgrade: (Advertisement, BoostPlan, Boolean, PaymentMethod) -> Unit,
    onApplyVerification: (String, String, String, String, PaymentMethod) -> Unit,
    onPostReview: (Advertisement, String, Int, String) -> Unit,
    onSubmitComplaint: (String, String, String?) -> Unit,
    onOpenAdminLogin: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(MainTab.PRODUCTS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedCondition by remember { mutableStateOf<ProductCondition?>(null) }
    var filterState by remember { mutableStateOf("") }
    var filterDistrict by remember { mutableStateOf("") }
    var filterCity by remember { mutableStateOf("") }
    var filterLocality by remember { mutableStateOf("") }
    var showLocationFilterDialog by remember { mutableStateOf(false) }
    var inspectedAd by remember { mutableStateOf<Advertisement?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage)
            onClearMessage()
        }
    }

    val currentModelOrNull = when (selectedTab) {
        MainTab.PRODUCTS -> AdModelType.PRODUCT
        MainTab.BUSINESSES -> AdModelType.BUSINESS
        MainTab.SERVICES -> AdModelType.SERVICE
        else -> null
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp
        val gridColumns = when {
            maxWidth >= 960.dp -> 3
            else -> 2
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (selectedTab != MainTab.POST_AD) {
                    FloatingActionButton(
                        onClick = { onOpenAiAssistant(currentModelOrNull, null) },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("ai_concierge_fab")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Voice & AI Concierge")
                            Text("Voice AI", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BrandLogoAvatar(
                                brandLogoUri = platformConfig.brandLogoUri,
                                brandName = platformConfig.effectiveBrandName(),
                                size = 34.dp
                            )
                            Column {
                                Text(platformConfig.effectiveBrandName(), fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${profile.city}, ${profile.state}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    actions = {
                        IconButton(
                            onClick = onToggleDarkMode,
                            modifier = Modifier.size(48.dp).testTag("home_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode"
                            )
                        }
                        ProfileStatusBadge(status = profile.resolvedProfileStatus())
                        Spacer(Modifier.width(8.dp))
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                MainTab.PRODUCTS -> Icons.Default.ShoppingBag
                                MainTab.BUSINESSES -> Icons.Default.Business
                                MainTab.SERVICES -> Icons.Default.Build
                                MainTab.POST_AD -> Icons.Default.AddCircle
                                MainTab.ACCOUNT -> Icons.Default.AccountCircle
                            }
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = {
                                    selectedTab = tab
                                    selectedCategory = "All"
                                },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        MainTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                MainTab.PRODUCTS -> Icons.Default.ShoppingBag
                                MainTab.BUSINESSES -> Icons.Default.Business
                                MainTab.SERVICES -> Icons.Default.Build
                                MainTab.POST_AD -> Icons.Default.AddCircle
                                MainTab.ACCOUNT -> Icons.Default.AccountCircle
                            }
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = {
                                    selectedTab = tab
                                    selectedCategory = "All"
                                },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                        },
                        label = "tab_transition"
                    ) { activeTab ->
                        when (activeTab) {
                            MainTab.PRODUCTS, MainTab.BUSINESSES, MainTab.SERVICES -> {
                                val activeModel = when (activeTab) {
                                    MainTab.PRODUCTS -> AdModelType.PRODUCT
                                    MainTab.BUSINESSES -> AdModelType.BUSINESS
                                    else -> AdModelType.SERVICE
                                }
                                MarketplaceBentoFeedContent(
                                    profile = profile,
                                    modelType = activeModel,
                                    gridColumns = gridColumns,
                                    activeAdsState = activeAdsState,
                                    categories = categories.filter { it.resolvedModelType() == activeModel },
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    selectedCategory = selectedCategory,
                                    onSelectCategory = { selectedCategory = it },
                                    selectedCondition = selectedCondition,
                                    onSelectCondition = { selectedCondition = it },
                                    locationSummary = listOf(filterLocality, filterCity, filterDistrict, filterState)
                                        .filter { it.isNotBlank() }
                                        .joinToString(", ")
                                        .ifBlank { "Near ${profile.city}" },
                                    filterState = filterState,
                                    filterDistrict = filterDistrict,
                                    filterCity = filterCity,
                                    filterLocality = filterLocality,
                                    onSwitchModel = { model ->
                                        selectedTab = when (model) {
                                            AdModelType.PRODUCT -> MainTab.PRODUCTS
                                            AdModelType.BUSINESS -> MainTab.BUSINESSES
                                            AdModelType.SERVICE -> MainTab.SERVICES
                                        }
                                        selectedCategory = "All"
                                    },
                                    onOpenLocationFilter = { showLocationFilterDialog = true },
                                    onOpenAiWithQuery = { q -> onOpenAiAssistant(activeModel, q) },
                                    onSelectAd = { ad ->
                                        inspectedAd = ad
                                        onSelectAdForReviews(ad.id)
                                    },
                                    brandName = platformConfig.effectiveBrandName(),
                                    brandLogoUri = platformConfig.brandLogoUri,
                                    onOpenAdminLogin = onOpenAdminLogin
                                )
                            }

                            MainTab.POST_AD -> {
                                val existingTrialCount = (myAdsState as? UiState.Success)?.data
                                    ?.count { it.isFreeTrialListing } ?: 0
                                PostListingScreen(
                                    profile = profile,
                                    platformConfig = platformConfig,
                                    existingTrialAdsCount = existingTrialCount,
                                    categories = categories,
                                    locations = locations,
                                    isBusy = isBusy,
                                    aiAssistantViewModel = aiAssistantViewModel,
                                    onActivateFreeTrial = onActivateFreeTrial,
                                    onGoToPlans = { selectedTab = MainTab.ACCOUNT },
                                    onPublishAd = onPublishAd,
                                    onSubmitSupportAppeal = { subj, desc ->
                                        onSubmitComplaint(subj, desc, null)
                                    }
                                )
                            }

                            MainTab.ACCOUNT -> {
                                AccountPlansScreen(
                                    profile = profile,
                                    myAdsState = myAdsState,
                                    myTransactionsState = myTransactionsState,
                                    myVerificationsState = myVerificationsState,
                                    myComplaintsState = myComplaintsState,
                                    platformConfig = platformConfig,
                                    isBusy = isBusy,
                                    isDarkMode = isDarkMode,
                                    voiceReadoutEnabled = voiceReadoutEnabled,
                                    onToggleDarkMode = onToggleDarkMode,
                                    onToggleVoiceReadout = onToggleVoiceReadout,
                                    onActivateFreeTrial = onActivateFreeTrial,
                                    onPurchasePlan = onPurchasePlan,
                                    onPurchaseAdUpgrade = onPurchaseAdUpgrade,
                                    onApplyVerification = onApplyVerification,
                                    onSubmitComplaint = onSubmitComplaint,
                                    onOpenAdminLogin = onOpenAdminLogin,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLocationFilterDialog) {
        LocationFilterDialog(
            locations = locations,
            initialState = filterState,
            initialDistrict = filterDistrict,
            initialCity = filterCity,
            initialLocality = filterLocality,
            onApply = { st, dist, cty, loc ->
                filterState = st
                filterDistrict = dist
                filterCity = cty
                filterLocality = loc
                showLocationFilterDialog = false
            },
            onReset = {
                filterState = ""
                filterDistrict = ""
                filterCity = ""
                filterLocality = ""
                showLocationFilterDialog = false
            },
            onDismiss = { showLocationFilterDialog = false }
        )
    }

    if (inspectedAd != null) {
        ListingDetailSheet(
            ad = inspectedAd!!,
            currentUserProfile = profile,
            reviews = selectedAdReviews,
            onAskAiAboutListing = { ad ->
                inspectedAd = null
                onSelectAdForReviews(null)
                onOpenAiAssistant(
                    ad.resolvedModelType(),
                    "Tell me key checks and a fair negotiation inquiry for \"${ad.title}\" (${ad.priceLabel}) in ${ad.city}."
                )
            },
            onAddReview = { rating, comment ->
                onPostReview(inspectedAd!!, profile.displayName, rating, comment)
            },
            onOpenPaidPlans = {
                inspectedAd = null
                onSelectAdForReviews(null)
                selectedTab = MainTab.ACCOUNT
            },
            onDismiss = {
                inspectedAd = null
                onSelectAdForReviews(null)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarketplaceBentoFeedContent(
    profile: UserProfile,
    modelType: AdModelType,
    gridColumns: Int,
    activeAdsState: UiState<List<Advertisement>>,
    categories: List<MarketplaceCategory>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    selectedCondition: ProductCondition?,
    onSelectCondition: (ProductCondition?) -> Unit,
    locationSummary: String,
    filterState: String,
    filterDistrict: String,
    filterCity: String,
    filterLocality: String,
    onSwitchModel: (AdModelType) -> Unit,
    onOpenLocationFilter: () -> Unit,
    onOpenAiWithQuery: (String?) -> Unit,
    onSelectAd: (Advertisement) -> Unit,
    brandName: String,
    brandLogoUri: String,
    onOpenAdminLogin: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var voiceFeedback by remember { mutableStateOf<String?>(null) }

    val launchVoiceSearch = rememberVoiceInputLauncher(
        onSpeechResult = { spoken ->
            voiceFeedback = null
            onSearchQueryChange(spoken)
        },
        onVoiceUnavailable = { msg -> voiceFeedback = msg }
    )

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    val modelIndex = AdModelType.entries.indexOf(modelType).coerceAtLeast(0)
    val heroPagerState = rememberPagerState(initialPage = modelIndex, pageCount = { AdModelType.entries.size })
    LaunchedEffect(modelIndex) {
        if (heroPagerState.currentPage != modelIndex) {
            heroPagerState.animateScrollToPage(modelIndex)
        }
    }
    LaunchedEffect(heroPagerState.currentPage) {
        val target = AdModelType.entries[heroPagerState.currentPage]
        if (target != modelType) {
            onSwitchModel(target)
        }
    }

    val allAds = (activeAdsState as? UiState.Success)?.data ?: emptyList()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            scope.launch {
                isRefreshing = true
                delay(550)
                isRefreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Personalized header strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "$greeting, ${profile.displayName.substringBefore(" ")}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Personalized for ${profile.city}, ${profile.state} • Pull down to refresh",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Swipeable Hero Card + Asymmetric Bento Quick-Action Pair
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.height(148.dp).fillMaxWidth()) {
                            HorizontalPager(state = heroPagerState, modifier = Modifier.fillMaxSize()) { page ->
                                val slideModel = AdModelType.entries[page]
                                val (drawableId, headline, subline) = when (slideModel) {
                                    AdModelType.PRODUCT -> Triple(
                                        R.drawable.img_bharat_hero_banner,
                                        "OLX Classified Marketplace",
                                        "New & used vehicles, mobiles, electronics, furniture & properties"
                                    )
                                    AdModelType.BUSINESS -> Triple(
                                        R.drawable.img_business_directory,
                                        "Justdial Business Directory",
                                        "Local shops, dealers, manufacturers & verified contractors"
                                    )
                                    AdModelType.SERVICE -> Triple(
                                        R.drawable.img_service_technicians,
                                        "Urban Company Services",
                                        "Electricians, plumbers, AC/appliance technicians & mechanics"
                                    )
                                }
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        painter = painterResource(id = drawableId),
                                        contentDescription = headline,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        BharatTealDark.copy(alpha = 0.25f),
                                                        BharatTealDark.copy(alpha = 0.88f)
                                                    )
                                                )
                                            )
                                            .padding(16.dp),
                                        contentAlignment = Alignment.BottomStart
                                    ) {
                                        Column {
                                            Text(
                                                headline,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.surface
                                            )
                                            Text(
                                                subline,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                            ) {
                                repeat(AdModelType.entries.size) { idx ->
                                    val selected = heroPagerState.currentPage == idx
                                    Box(
                                        modifier = Modifier
                                            .height(7.dp)
                                            .width(if (selected) 20.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) BharatSaffron else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                                    )
                                }
                            }
                        }
                    }

                    // 2-column Bento Control Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenLocationFilter)
                                .testTag("bento_location_tile")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Location", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        locationSummary,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Default.FilterList, contentDescription = "Filter", modifier = Modifier.size(16.dp))
                            }
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenAiWithQuery(searchQuery.takeIf { it.isNotBlank() }) }
                                .testTag("bento_ai_tile")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Smart Concierge", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = "${allAds.count { it.resolvedModelType() == modelType }} live • Ask AI",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search + Voice Mic + AI prompt bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchQueryChange("") },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                                IconButton(
                                    onClick = launchVoiceSearch,
                                    modifier = Modifier.size(48.dp).testTag("voice_search_button")
                                ) {
                                    Icon(
                                        Icons.Default.Mic,
                                        contentDescription = "Voice search",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        },
                        placeholder = {
                            Text(
                                when (modelType) {
                                    AdModelType.PRODUCT -> "Search or speak: cars, phones, electronics..."
                                    AdModelType.BUSINESS -> "Search or speak: shops, dealers, factories..."
                                    AdModelType.SERVICE -> "Search or speak: electrician, plumber, AC..."
                                }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("marketplace_search_input")
                    )

                    AnimatedVisibility(visible = !voiceFeedback.isNullOrBlank()) {
                        Text(
                            text = voiceFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    if (modelType == AdModelType.PRODUCT) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(null to "All Items", ProductCondition.NEW to "Brand New", ProductCondition.USED to "Pre-Owned").forEach { (cond, label) ->
                                FilterChip(
                                    selected = selectedCondition == cond,
                                    onClick = { onSelectCondition(cond) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == "All",
                            onClick = { onSelectCategory("All") },
                            label = { Text("All Categories") }
                        )
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat.name,
                                onClick = { onSelectCategory(cat.name) },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
            }

            when (activeAdsState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(activeAdsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val q = searchQuery.trim().lowercase()
                    val filtered = activeAdsState.data.filter { ad ->
                        ad.resolvedModelType() == modelType &&
                            (selectedCategory == "All" || ad.category.equals(selectedCategory, ignoreCase = true)) &&
                            (modelType != AdModelType.PRODUCT || selectedCondition == null || ad.resolvedCondition() == selectedCondition) &&
                            (filterState.isBlank() || ad.state.contains(filterState, ignoreCase = true)) &&
                            (filterDistrict.isBlank() || ad.district.contains(filterDistrict, ignoreCase = true)) &&
                            (filterCity.isBlank() || ad.city.contains(filterCity, ignoreCase = true)) &&
                            (filterLocality.isBlank() || ad.locality.contains(filterLocality, ignoreCase = true)) &&
                            (q.isBlank() || ad.title.lowercase().contains(q) || ad.description.lowercase().contains(q) || ad.category.lowercase().contains(q) || ad.city.lowercase().contains(q))
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("No ${modelType.label} listings match yet.", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Publish via Post Ad or ask Voice AI to explore options near ${profile.city}.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(onClick = { onOpenAiWithQuery("Suggest popular ${modelType.label} categories in ${profile.city}") }) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Ask AI Concierge")
                                    }
                                }
                            }
                        }
                    } else {
                        val rows = filtered.chunked(gridColumns)
                        items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowAds ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowAds.forEach { ad ->
                                    BentoListingGridCard(
                                        ad = ad,
                                        onClick = { onSelectAd(ad) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(gridColumns - rowAds.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item {
                AppFooterWithAdminLink(
                    onOpenAdminLogin = onOpenAdminLogin,
                    brandName = brandName,
                    brandLogoUri = brandLogoUri
                )
            }
        }
    }
}

@Composable
private fun BentoListingGridCard(
    ad: Advertisement,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = if (ad.featured) 4.dp else 1.dp),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("listing_card_${ad.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (!ad.imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = ad.imageUri,
                        contentDescription = ad.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (ad.resolvedModelType()) {
                                AdModelType.PRODUCT -> Icons.Default.ShoppingBag
                                AdModelType.BUSINESS -> Icons.Default.Business
                                AdModelType.SERVICE -> Icons.Default.Build
                            },
                            contentDescription = ad.category,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (ad.featured) FeaturedBadge()
                    if (ad.businessVerified) VerifiedBusinessBadge()
                }
                if (ad.resolvedModelType() == AdModelType.PRODUCT) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                    ) {
                        Text(
                            text = ad.resolvedCondition().label,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    ad.priceLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    ad.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${ad.city}, ${ad.state}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (ad.reviewCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = BharatGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${ad.rating} (${ad.reviewCount})", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationFilterDialog(
    locations: List<MarketplaceLocation>,
    initialState: String,
    initialDistrict: String,
    initialCity: String,
    initialLocality: String,
    onApply: (String, String, String, String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var st by remember { mutableStateOf(initialState) }
    var dist by remember { mutableStateOf(initialDistrict) }
    var cty by remember { mutableStateOf(initialCity) }
    var loc by remember { mutableStateOf(initialLocality) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter by India Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quick pick or type State, District, City, or Locality:", style = MaterialTheme.typography.bodyMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    locations.take(6).forEach { item ->
                        FilterChip(
                            selected = cty == item.city && loc == item.locality,
                            onClick = {
                                st = item.state; dist = item.district; cty = item.city; loc = item.locality
                            },
                            label = { Text("${item.city} (${item.locality})") }
                        )
                    }
                }
                OutlinedTextField(value = st, onValueChange = { st = it }, label = { Text("State") }, singleLine = true)
                OutlinedTextField(value = dist, onValueChange = { dist = it }, label = { Text("District") }, singleLine = true)
                OutlinedTextField(value = cty, onValueChange = { cty = it }, label = { Text("City / Town") }, singleLine = true)
                OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Locality") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onApply(st, dist, cty, loc) }) { Text("Apply Filter") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) { Text("Reset") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListingDetailSheet(
    ad: Advertisement,
    currentUserProfile: UserProfile,
    reviews: List<Review>,
    onAskAiAboutListing: (Advertisement) -> Unit,
    onAddReview: (Int, String) -> Unit,
    onOpenPaidPlans: () -> Unit,
    onDismiss: () -> Unit
) {
    var reviewRating by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    val canViewPhone = currentUserProfile.hasValidPaidMembership()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (ad.featured) FeaturedBadge()
                if (ad.businessVerified) VerifiedBusinessBadge()
                Text(ad.category, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text(ad.title, style = MaterialTheme.typography.headlineMedium)
            Text(ad.priceLabel, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            Text(ad.description, style = MaterialTheme.typography.bodyLarge)
            if (!ad.businessAddress.isNullOrBlank()) {
                Text("Address: ${ad.businessAddress}", style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                "Location: ${ad.locality}, ${ad.city}, ${ad.district}, ${ad.state}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (ad.expiryMillis > 0L) {
                Text(
                    text = (if (ad.isFreeTrialListing) "Free Trial Listing • " else "") +
                        "Valid till ${dateFmt.format(Date(ad.expiryMillis))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Seller / Provider: ${ad.sellerName}", style = MaterialTheme.typography.titleMedium)
                            Text("Member ID: ${ad.sellerMemberId}", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (canViewPhone) ad.sellerPhone else maskPhoneNumberForDisplay(ad.sellerPhone),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.testTag("listing_phone_display")
                            )
                        }
                    }
                    if (canViewPhone) {
                        Text(
                            text = "Paid Membership Contact Access • Valid till ${dateFmt.format(Date(currentUserProfile.subscriptionExpiryMillis))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Phone visible for paid customers within validity time only.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onOpenPaidPlans,
                                modifier = Modifier.testTag("unlock_phone_upgrade_button")
                            ) {
                                Text("Upgrade Plan")
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { onAskAiAboutListing(ad) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ask AI Concierge About This Listing")
            }

            HorizontalDivider()
            Text("Customer Reviews (${reviews.size})", style = MaterialTheme.typography.titleMedium)
            if (currentUserProfile.userId != ad.sellerUid) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Rate:", style = MaterialTheme.typography.bodyMedium)
                    (1..5).forEach { star ->
                        IconButton(onClick = { reviewRating = star }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= reviewRating) BharatGold else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        label = { Text("Write a review") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (reviewComment.trim().length >= 2) {
                                onAddReview(reviewRating, reviewComment)
                                reviewComment = ""
                            }
                        },
                        modifier = Modifier.height(48.dp)
                    ) { Text("Post") }
                }
            }
            reviews.take(4).forEach { rev ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(rev.reviewerName, style = MaterialTheme.typography.labelLarge)
                            Text("${rev.rating} ★", color = BharatGold, style = MaterialTheme.typography.labelLarge)
                        }
                        Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
