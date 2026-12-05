package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.export.ExportFormat
import com.example.data.export.ReportExportManager
import com.example.data.model.AdModelType
import com.example.data.model.AdminSection
import com.example.data.model.ProfileStatus
import com.example.data.repository.AuthHelper
import com.example.ui.components.BrandLogoAvatar
import com.example.ui.state.UiState
import com.example.ui.theme.BharatTeal
import com.example.ui.theme.StatusDeletedRed
import com.example.ui.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun AdminLoginGateScreen(
    currentUser: FirebaseUser?,
    onAuthorizedAdminReady: (String) -> Unit,
    onBackToMarketplace: () -> Unit,
    onSignOutCurrent: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentUser?.uid, currentUser?.email, currentUser?.isEmailVerified) {
        if (AuthHelper.isAuthorizedAdmin(currentUser)) {
            onAuthorizedAdminReady(currentUser!!.uid)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = "Super Admin Portal", tint = BharatTeal, modifier = Modifier.size(48.dp))
                Text("SUPER ADMIN PORTAL", style = MaterialTheme.typography.headlineMedium, color = BharatTeal)
                Text("Route: /admin/login", style = MaterialTheme.typography.labelSmall)
                Text(
                    "Restricted exclusively to authorized administrator Google account (${AuthHelper.SUPER_ADMIN_EMAIL}). No public admin registration exists.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                if (currentUser != null && !AuthHelper.isAuthorizedAdmin(currentUser)) {
                    Card(colors = CardDefaults.cardColors(containerColor = StatusDeletedRed.copy(alpha = 0.12f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = StatusDeletedRed)
                                Spacer(Modifier.width(8.dp))
                                Text("Access Denied: Unauthorized Account", color = StatusDeletedRed, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "Signed in as ${currentUser.email ?: "unknown"}. Only ${AuthHelper.SUPER_ADMIN_EMAIL} is permitted to enter /admin/dashboard.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            OutlinedButton(onClick = onSignOutCurrent) {
                                Text("Sign Out & Switch to Admin Account")
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            authError = null
                            isLoading = true
                            AuthHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    authError = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = BharatTeal),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_google_signin_button")
                    ) {
                        if (isLoading) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                        else Text("Sign in with Google (Super Admin)")
                    }
                }

                if (!authError.isNullOrBlank()) {
                    Text(authError!!, color = StatusDeletedRed, style = MaterialTheme.typography.bodyMedium)
                }

                OutlinedButton(onClick = onBackToMarketplace, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Return to DEAL FIX")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onLogoutToMarketplace: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedSection by viewModel.selectedSection.collectAsStateWithLifecycle()
    val datePreset by viewModel.datePreset.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val usersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val adsState by viewModel.allAdsState.collectAsStateWithLifecycle()
    val txState by viewModel.allTransactionsState.collectAsStateWithLifecycle()
    val verificationsState by viewModel.verificationsState.collectAsStateWithLifecycle()
    val whatsappState by viewModel.whatsappLogsState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val locationsState by viewModel.locationsState.collectAsStateWithLifecycle()
    val complaintsState by viewModel.complaintsState.collectAsStateWithLifecycle()
    val logsState by viewModel.adminLogsState.collectAsStateWithLifecycle()
    val config by viewModel.platformConfig.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage!!)
            viewModel.clearMessage()
        }
    }

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val ads = (adsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (txState as? UiState.Success)?.data ?: emptyList()
    val verifications = (verificationsState as? UiState.Success)?.data ?: emptyList()
    val waLogs = (whatsappState as? UiState.Success)?.data ?: emptyList()
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val locations = (locationsState as? UiState.Success)?.data ?: emptyList()
    val complaints = (complaintsState as? UiState.Success)?.data ?: emptyList()
    val logs = (logsState as? UiState.Success)?.data ?: emptyList()

    val exportHandler: (ExportFormat) -> Unit = { fmt ->
        ReportExportManager.exportTransactionsReport(context, fmt, stats, transactions)
            .onSuccess { file -> ReportExportManager.shareFile(context, file, fmt) }
            .onFailure { err ->
                scope.launch { snackbarHostState.showSnackbar(err.localizedMessage ?: "Export failed") }
            }
    }

    val sidebarContent: @Composable (Boolean) -> Unit = { closeOnTap ->
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(280.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                BrandLogoAvatar(
                    brandLogoUri = config.brandLogoUri,
                    brandName = config.effectiveBrandName(),
                    size = 36.dp
                )
                Column {
                    Text(
                        text = config.effectiveBrandName(),
                        style = MaterialTheme.typography.titleMedium,
                        color = BharatTeal,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "SUPER ADMIN PORTAL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = "${AuthHelper.SUPER_ADMIN_EMAIL} • /admin/dashboard",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            AdminSection.entries.forEachIndexed { idx, section ->
                NavigationDrawerItem(
                    label = { Text("${idx + 1}. ${section.title}") },
                    selected = selectedSection == section,
                    onClick = {
                        if (section == AdminSection.LOGOUT) {
                            viewModel.logLogoutAndComplete(onLogoutToMarketplace)
                        } else {
                            viewModel.selectSection(section)
                        }
                        if (closeOnTap) {
                            scope.launch { drawerState.close() }
                        }
                    },
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .testTag("admin_menu_${section.name.lowercase()}")
                )
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BrandLogoAvatar(
                                    brandLogoUri = config.brandLogoUri,
                                    brandName = config.effectiveBrandName(),
                                    size = 30.dp
                                )
                                Text("${config.effectiveBrandName()} Admin • ${selectedSection.title}")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        navigationIcon = {
                            if (!wide) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("admin_menu_drawer_button")
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Open Admin Menu")
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = onToggleDarkMode, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode"
                                )
                            }
                            IconButton(onClick = onLogoutToMarketplace, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Marketplace")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (selectedSection) {
                        AdminSection.DASHBOARD -> AdminDashboardOverviewSection(
                            stats = stats,
                            selectedPreset = datePreset,
                            onSelectPreset = { viewModel.selectDatePreset(it) },
                            onExport = exportHandler
                        )
                        AdminSection.USER_MANAGEMENT -> AdminUsersSection(
                            title = "User Management (All Registered Profiles)",
                            users = users,
                            allAds = ads,
                            allTransactions = transactions,
                            onActivate = viewModel::activateProfile,
                            onSuspend = viewModel::suspendProfile,
                            onDelete = viewModel::deleteProfile
                        )
                        AdminSection.PROFILE_ACTIVATION -> AdminUsersSection(
                            title = "Profile Activation Queue",
                            users = users,
                            allAds = ads,
                            allTransactions = transactions,
                            lockedStatusFilter = ProfileStatus.INACTIVE,
                            onActivate = viewModel::activateProfile,
                            onSuspend = viewModel::suspendProfile,
                            onDelete = viewModel::deleteProfile
                        )
                        AdminSection.SUSPENDED_PROFILES -> AdminUsersSection(
                            title = "Suspended Profiles",
                            users = users,
                            allAds = ads,
                            allTransactions = transactions,
                            lockedStatusFilter = ProfileStatus.SUSPENDED,
                            onActivate = viewModel::activateProfile,
                            onSuspend = viewModel::suspendProfile,
                            onDelete = viewModel::deleteProfile
                        )
                        AdminSection.DELETED_PROFILES -> AdminUsersSection(
                            title = "Deleted & Anonymized Profiles",
                            users = users,
                            allAds = ads,
                            allTransactions = transactions,
                            lockedStatusFilter = ProfileStatus.DELETED,
                            onActivate = viewModel::activateProfile,
                            onSuspend = viewModel::suspendProfile,
                            onDelete = viewModel::deleteProfile
                        )
                        AdminSection.ADVERTISEMENT_MANAGEMENT -> AdminAdsSection(
                            title = "Advertisement Management (All Listings)",
                            ads = ads,
                            users = users,
                            onUpdateStatus = viewModel::updateAdStatus,
                            onToggleFeatured = viewModel::setAdFeatured,
                            onEditAd = viewModel::editAd
                        )
                        AdminSection.PRODUCT_ADVERTISEMENTS -> AdminAdsSection(
                            title = "Product Advertisements (OLX Classifieds)",
                            ads = ads,
                            users = users,
                            lockedModelType = AdModelType.PRODUCT,
                            onUpdateStatus = viewModel::updateAdStatus,
                            onToggleFeatured = viewModel::setAdFeatured,
                            onEditAd = viewModel::editAd
                        )
                        AdminSection.BUSINESS_DIRECTORY -> AdminAdsSection(
                            title = "Business Directory Listings (Justdial)",
                            ads = ads,
                            users = users,
                            lockedModelType = AdModelType.BUSINESS,
                            onUpdateStatus = viewModel::updateAdStatus,
                            onToggleFeatured = viewModel::setAdFeatured,
                            onEditAd = viewModel::editAd
                        )
                        AdminSection.SERVICE_ADVERTISEMENTS -> AdminAdsSection(
                            title = "Service Advertisements (Urban Company)",
                            ads = ads,
                            users = users,
                            lockedModelType = AdModelType.SERVICE,
                            onUpdateStatus = viewModel::updateAdStatus,
                            onToggleFeatured = viewModel::setAdFeatured,
                            onEditAd = viewModel::editAd
                        )
                        AdminSection.FEATURED_ADVERTISEMENTS -> AdminAdsSection(
                            title = "Featured Advertisements",
                            ads = ads,
                            users = users,
                            onlyFeatured = true,
                            onUpdateStatus = viewModel::updateAdStatus,
                            onToggleFeatured = viewModel::setAdFeatured,
                            onEditAd = viewModel::editAd
                        )
                        AdminSection.SUBSCRIPTION_MANAGEMENT -> AdminSubscriptionsSection(
                            rechargeOnly = false,
                            users = users,
                            stats = stats,
                            config = config,
                            onSaveConfig = viewModel::saveConfig
                        )
                        AdminSection.RECHARGE_MANAGEMENT -> AdminSubscriptionsSection(
                            rechargeOnly = true,
                            users = users,
                            stats = stats,
                            config = config,
                            onSaveConfig = viewModel::saveConfig
                        )
                        AdminSection.PAYMENT_TRANSACTIONS -> AdminTransactionsSection(
                            transactions = transactions,
                            stats = stats,
                            onApproveRefund = viewModel::approveRefund,
                            onExport = exportHandler
                        )
                        AdminSection.REVENUE_DASHBOARD -> AdminRevenueDashboardSection(
                            stats = stats,
                            config = config,
                            onSaveConfig = viewModel::saveConfig
                        )
                        AdminSection.BUSINESS_VERIFICATION -> AdminVerificationsSection(
                            requests = verifications,
                            onReview = viewModel::reviewVerification
                        )
                        AdminSection.WHATSAPP_NOTIFICATIONS -> AdminWhatsAppSection(
                            logs = waLogs,
                            config = config,
                            onSaveConfig = viewModel::saveConfig,
                            onRetryLog = viewModel::retryWhatsApp
                        )
                        AdminSection.CATEGORY_MANAGEMENT -> AdminCatalogAndOpsSection(
                            mode = "CATEGORIES", categories = categories, locations = locations,
                            complaints = complaints, logs = logs, stats = stats, config = config,
                            selectedPreset = datePreset, onSelectPreset = { viewModel.selectDatePreset(it) },
                            onExport = exportHandler, onAddCategory = viewModel::addCategory,
                            onToggleCategory = viewModel::toggleCategory, onAddLocation = viewModel::addLocation,
                            onToggleLocation = viewModel::toggleLocation, onResolveComplaint = viewModel::resolveComplaint,
                            onSaveConfig = viewModel::saveConfig
                        )
                        AdminSection.LOCATION_MANAGEMENT -> AdminCatalogAndOpsSection(
                            mode = "LOCATIONS", categories = categories, locations = locations,
                            complaints = complaints, logs = logs, stats = stats, config = config,
                            selectedPreset = datePreset, onSelectPreset = { viewModel.selectDatePreset(it) },
                            onExport = exportHandler, onAddCategory = viewModel::addCategory,
                            onToggleCategory = viewModel::toggleCategory, onAddLocation = viewModel::addLocation,
                            onToggleLocation = viewModel::toggleLocation, onResolveComplaint = viewModel::resolveComplaint,
                            onSaveConfig = viewModel::saveConfig
                        )
                        AdminSection.CUSTOMER_COMPLAINTS -> AdminCatalogAndOpsSection(
                            mode = "COMPLAINTS", categories = categories, locations = locations,
                            complaints = complaints, logs = logs, stats = stats, config = config,
                            selectedPreset = datePreset, onSelectPreset = { viewModel.selectDatePreset(it) },
                            onExport = exportHandler, onAddCategory = viewModel::addCategory,
                            onToggleCategory = viewModel::toggleCategory, onAddLocation = viewModel::addLocation,
                            onToggleLocation = viewModel::toggleLocation, onResolveComplaint = viewModel::resolveComplaint,
                            onSaveConfig = viewModel::saveConfig
                        )
                        AdminSection.REPORTS_ANALYTICS -> AdminCatalogAndOpsSection(
                            mode = "REPORTS", categories = categories, locations = locations,
                            complaints = complaints, logs = logs, stats = stats, config = config,
                            selectedPreset = datePreset, onSelectPreset = { viewModel.selectDatePreset(it) },
                            onExport = exportHandler, onAddCategory = viewModel::addCategory,
                            onToggleCategory = viewModel::toggleCategory, onAddLocation = viewModel::addLocation,
                            onToggleLocation = viewModel::toggleLocation, onResolveComplaint = viewModel::resolveComplaint,
                            onSaveConfig = viewModel::saveConfig
                        )
                        AdminSection.ADMIN_ACTIVITY_LOGS -> AdminCatalogAndOpsSection(
                            mode = "LOGS", categories = categories, locations = locations,
                            complaints = complaints, logs = logs, stats = stats, config = config,
                            selectedPreset = datePreset, onSelectPreset = { viewModel.selectDatePreset(it) },
                            onExport = exportHandler, onAddCategory = viewModel::addCategory,
                            onToggleCategory = viewModel::toggleCategory, onAddLocation = viewModel::addLocation,
                            onToggleLocation = viewModel::toggleLocation, onResolveComplaint = viewModel::resolveComplaint,
                            onSaveConfig = viewModel::saveConfig
                        )
                        AdminSection.WEBSITE_SETTINGS -> AdminCatalogAndOpsSection(
                            mode = "SETTINGS", categories = categories, locations = locations,
                            complaints = complaints, logs = logs, stats = stats, config = config,
                            selectedPreset = datePreset, onSelectPreset = { viewModel.selectDatePreset(it) },
                            onExport = exportHandler, onAddCategory = viewModel::addCategory,
                            onToggleCategory = viewModel::toggleCategory, onAddLocation = viewModel::addLocation,
                            onToggleLocation = viewModel::toggleLocation, onResolveComplaint = viewModel::resolveComplaint,
                            onSaveConfig = viewModel::saveConfig
                        )
                        AdminSection.LOGOUT -> {}
                    }
                }
            }
        }

        if (wide) {
            PermanentNavigationDrawer(
                drawerContent = { PermanentDrawerSheet { sidebarContent(false) } },
                content = mainScaffold
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = { ModalDrawerSheet { sidebarContent(true) } },
                content = mainScaffold
            )
        }
    }
}
