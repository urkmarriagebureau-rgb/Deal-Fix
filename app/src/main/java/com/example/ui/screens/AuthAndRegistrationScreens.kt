package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.MarketplaceLocation
import com.example.data.model.UserType
import com.example.data.repository.AuthHelper
import com.example.ui.components.AppFooterWithAdminLink
import com.example.ui.components.BrandLogoAvatar
import com.example.ui.theme.BharatSaffron
import com.example.ui.theme.BharatTeal
import com.example.ui.theme.BharatTealDark
import com.example.ui.theme.StatusActiveGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthLandingScreen(
    isDarkMode: Boolean,
    brandName: String = "DEAL FIX",
    brandLogoUri: String = "",
    onToggleDarkMode: () -> Unit,
    onOpenAiAssistant: (String?) -> Unit,
    onAuthSuccess: () -> Unit,
    onOpenAdminLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val pagerSlides = remember {
        listOf(
            Triple(
                R.drawable.img_bharat_hero_banner,
                "OLX Classifieds • India",
                "Swipe across Vehicles, Mobiles, Electronics, Furniture, Properties & Machinery"
            ),
            Triple(
                R.drawable.img_business_directory,
                "Justdial Business Directory",
                "Local Shops, Dealers, Manufacturers, Service Centres & Verified Contractors"
            ),
            Triple(
                R.drawable.img_service_technicians,
                "Urban Company Services",
                "Electricians, Plumbers, AC & Appliance Technicians, Mechanics & Painters"
            )
        )
    }
    val pagerState = rememberPagerState(pageCount = { pagerSlides.size })

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrandLogoAvatar(brandLogoUri = brandLogoUri, brandName = brandName, size = 34.dp)
                        Column {
                            Text(brandName.ifBlank { "DEAL FIX" }, fontWeight = FontWeight.Bold)
                            Text(
                                "CLASSIFIEDS • DIRECTORY • SERVICES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(
                        onClick = { onOpenAiAssistant(null) },
                        modifier = Modifier.size(48.dp).testTag("landing_ai_button")
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = "Open Voice & AI Concierge",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.size(48.dp).testTag("landing_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWide = maxWidth >= 720.dp
            Column(
                modifier = Modifier
                    .widthIn(max = if (isWide) 840.dp else 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Swipeable Bento Hero Pager
                Card(
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.height(196.dp).fillMaxWidth()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val (drawableId, title, subtitle) = pagerSlides[page]
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = drawableId),
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    BharatTealDark.copy(alpha = 0.2f),
                                                    BharatTealDark.copy(alpha = 0.88f)
                                                )
                                            )
                                        )
                                        .padding(18.dp),
                                    contentAlignment = Alignment.BottomStart
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(
                                            color = BharatSaffron,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "SWIPE MODEL ${page + 1}/3",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.surface
                                        )
                                        Text(
                                            subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                        }

                        // Pager indicators
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                        ) {
                            repeat(pagerSlides.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .height(8.dp)
                                        .width(if (active) 22.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) BharatSaffron
                                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                                        )
                                )
                            }
                        }
                    }
                }

                // Bento Grid: 2x2 Interactive Modules + Voice AI Layer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoShowcaseTile(
                        icon = Icons.Default.ShoppingBag,
                        title = "Classifieds",
                        subtitle = "New & Used Deals",
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                        modifier = Modifier.weight(1f)
                    )
                    BentoShowcaseTile(
                        icon = Icons.Default.Business,
                        title = "Directory",
                        subtitle = "Shops & Dealers",
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoShowcaseTile(
                        icon = Icons.Default.Build,
                        title = "Services",
                        subtitle = "Verified Technicians",
                        accent = MaterialTheme.colorScheme.tertiary,
                        onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                        modifier = Modifier.weight(1f)
                    )
                    BentoShowcaseTile(
                        icon = Icons.Default.Mic,
                        title = "Voice & AI",
                        subtitle = "Hands-free Concierge",
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = { onOpenAiAssistant(null) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Auth Action Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Sign in to explore live listings across India, post ads & book technicians",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )

                        Button(
                            onClick = {
                                errorMessage = null
                                isLoading = true
                                AuthHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_signin_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text("Continue with Google", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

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
private fun BentoShowcaseTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberRegistrationScreen(
    googleEmail: String,
    googleDisplayName: String,
    googlePhotoUrl: String?,
    locations: List<MarketplaceLocation>,
    isBusy: Boolean,
    onRegisterSubmit: (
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
        businessAddress: String?
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayName by remember { mutableStateOf(googleDisplayName.ifBlank { "" }) }
    var email by remember { mutableStateOf(googleEmail) }
    var generatedEmailOtp by remember { mutableStateOf<String?>(null) }
    var emailOtpInput by remember { mutableStateOf("") }
    var emailOtpVerified by remember { mutableStateOf(false) }

    var mobileNumber by remember { mutableStateOf("") }
    var generatedMobileOtp by remember { mutableStateOf<String?>(null) }
    var mobileOtpInput by remember { mutableStateOf("") }
    var mobileVerified by remember { mutableStateOf(false) }

    var userType by remember { mutableStateOf(UserType.INDIVIDUAL) }
    var selectedState by remember { mutableStateOf(locations.firstOrNull()?.state ?: "Maharashtra") }
    var selectedDistrict by remember { mutableStateOf(locations.firstOrNull()?.district ?: "Pune") }
    var selectedCity by remember { mutableStateOf(locations.firstOrNull()?.city ?: "Pune") }
    var selectedLocality by remember { mutableStateOf(locations.firstOrNull()?.locality ?: "Kothrud") }
    var businessName by remember { mutableStateOf("") }
    var businessAddress by remember { mutableStateOf("") }
    var whatsappConsent by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val progress = listOf(
        emailOtpVerified,
        displayName.trim().length >= 2,
        mobileVerified,
        selectedState.isNotBlank() && selectedCity.isNotBlank()
    ).count { it } / 4f

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("DEAL FIX Onboarding") },
                actions = {
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.padding(end = 8.dp)) {
                        Text("Switch Account")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                )
                Text("Verify your email OTP, mobile number & location to activate your DEAL FIX account.", style = MaterialTheme.typography.bodyMedium)

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("1. Email & OTP Verification", style = MaterialTheme.typography.titleMedium)
                            if (emailOtpVerified) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = StatusActiveGreen, modifier = Modifier.size(18.dp))
                            }
                        }
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it; emailOtpVerified = false },
                            label = { Text("Email Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("reg_email_input")
                        )
                        if (!emailOtpVerified) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = {
                                        if (email.contains("@")) {
                                            generatedEmailOtp = (100000..999999).random().toString()
                                            validationError = null
                                        } else {
                                            validationError = "Enter a valid email address first."
                                        }
                                    },
                                    modifier = Modifier.testTag("send_email_otp_button")
                                ) { Text(if (generatedEmailOtp == null) "Send Email OTP" else "Resend OTP") }
                                if (generatedEmailOtp != null) {
                                    Text("OTP: $generatedEmailOtp", style = MaterialTheme.typography.labelSmall, color = BharatSaffron)
                                }
                            }
                            if (generatedEmailOtp != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = emailOtpInput,
                                        onValueChange = { emailOtpInput = it },
                                        label = { Text("Enter 6-digit Email OTP") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("email_otp_input")
                                    )
                                    Button(
                                        onClick = {
                                            if (emailOtpInput.trim() == generatedEmailOtp) {
                                                emailOtpVerified = true
                                                validationError = null
                                            } else {
                                                validationError = "Incorrect Email OTP."
                                            }
                                        },
                                        modifier = Modifier.testTag("verify_email_otp_button")
                                    ) { Text("Verify") }
                                }
                            }
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("2. Member Type & Details", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Full Name / Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("reg_name_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            UserType.entries.forEach { type ->
                                FilterChip(
                                    selected = userType == type,
                                    onClick = { userType = type },
                                    label = { Text(type.label.substringBefore(" ")) }
                                )
                            }
                        }
                        if (userType != UserType.INDIVIDUAL) {
                            OutlinedTextField(
                                value = businessName,
                                onValueChange = { businessName = it },
                                label = { Text("Business / Service Centre Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = businessAddress,
                                onValueChange = { businessAddress = it },
                                label = { Text("Shop / Office Address") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("3. Mobile Verification & WhatsApp", style = MaterialTheme.typography.titleMedium)
                            if (mobileVerified) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = StatusActiveGreen, modifier = Modifier.size(18.dp))
                            }
                        }
                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { mobileNumber = it; mobileVerified = false },
                            label = { Text("Mobile Number (+91)") },
                            placeholder = { Text("e.g. +919876543210") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("reg_mobile_input")
                        )
                        if (!mobileVerified) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = {
                                        val digits = mobileNumber.filter { it.isDigit() }
                                        if (digits.length >= 10) {
                                            generatedMobileOtp = (100000..999999).random().toString()
                                            validationError = null
                                        } else {
                                            validationError = "Enter a valid 10-digit Indian mobile number."
                                        }
                                    },
                                    modifier = Modifier.testTag("send_mobile_otp_button")
                                ) { Text(if (generatedMobileOtp == null) "Send Mobile OTP" else "Resend OTP") }
                                if (generatedMobileOtp != null) {
                                    Text("OTP: $generatedMobileOtp", style = MaterialTheme.typography.labelSmall, color = BharatSaffron)
                                }
                            }
                            if (generatedMobileOtp != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = mobileOtpInput,
                                        onValueChange = { mobileOtpInput = it },
                                        label = { Text("Enter Mobile OTP") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("mobile_otp_input")
                                    )
                                    Button(
                                        onClick = {
                                            if (mobileOtpInput.trim() == generatedMobileOtp) {
                                                mobileVerified = true
                                                validationError = null
                                            } else {
                                                validationError = "Incorrect Mobile OTP."
                                            }
                                        },
                                        modifier = Modifier.testTag("verify_mobile_otp_button")
                                    ) { Text("Verify") }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = whatsappConsent,
                                onCheckedChange = { whatsappConsent = it },
                                modifier = Modifier.testTag("whatsapp_consent_checkbox")
                            )
                            Text(
                                text = "I consent to receive my DEAL FIX welcome message & account alerts via official DEAL FIX WhatsApp.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("4. Location in India", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = selectedState, onValueChange = { selectedState = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = selectedDistrict, onValueChange = { selectedDistrict = it }, label = { Text("District") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = selectedCity, onValueChange = { selectedCity = it }, label = { Text("City / Town") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = selectedLocality, onValueChange = { selectedLocality = it }, label = { Text("Locality") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                Button(
                    onClick = {
                        when {
                            displayName.trim().length < 2 -> validationError = "Please enter your full name."
                            !emailOtpVerified -> validationError = "Please verify your Email OTP first."
                            !mobileVerified || mobileNumber.trim().length < 8 -> validationError = "Please verify your Mobile OTP before registration."
                            selectedState.isBlank() || selectedDistrict.isBlank() || selectedCity.isBlank() || selectedLocality.isBlank() ->
                                validationError = "Please enter your State, District, City, and Locality."
                            else -> {
                                validationError = null
                                onRegisterSubmit(
                                    displayName,
                                    email,
                                    emailOtpVerified,
                                    mobileNumber,
                                    mobileVerified,
                                    whatsappConsent,
                                    userType,
                                    selectedState,
                                    selectedDistrict,
                                    selectedCity,
                                    selectedLocality,
                                    businessName.takeIf { it.isNotBlank() },
                                    businessAddress.takeIf { it.isNotBlank() }
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("complete_registration_button")
                ) {
                    if (isBusy) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                    else Text("Complete Registration & Join DEAL FIX")
                }
            }
        }
    }
}
