package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AdStatus
import com.example.data.model.ProfileStatus
import com.example.ui.theme.BharatGold
import com.example.ui.theme.BharatSaffronLight
import com.example.ui.theme.BharatTextPrimary
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusActiveGreenBg
import com.example.ui.theme.StatusDeletedRed
import com.example.ui.theme.StatusDeletedRedBg
import com.example.ui.theme.StatusInactiveGrey
import com.example.ui.theme.StatusInactiveGreyBg
import com.example.ui.theme.StatusSuspendedOrange
import com.example.ui.theme.StatusSuspendedOrangeBg
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueBg

@Composable
fun BrandLogoAvatar(
    brandLogoUri: String?,
    brandName: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val cleanUri = brandLogoUri?.trim().orEmpty()
    val shape = RoundedCornerShape(10.dp)
    val defaultLogoPainter = painterResource(id = R.drawable.ic_dealfix_logo)
    if (cleanUri.isNotEmpty()) {
        AsyncImage(
            model = cleanUri,
            contentDescription = "$brandName logo",
            placeholder = defaultLogoPainter,
            error = defaultLogoPainter,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    } else {
        Image(
            painter = defaultLogoPainter,
            contentDescription = "$brandName logo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    }
}

@Composable
fun ProfileStatusBadge(status: ProfileStatus, modifier: Modifier = Modifier) {
    val (fg, bg) = when (status) {
        ProfileStatus.ACTIVE -> StatusActiveGreen to StatusActiveGreenBg
        ProfileStatus.SUSPENDED -> StatusSuspendedOrange to StatusSuspendedOrangeBg
        ProfileStatus.DELETED -> StatusDeletedRed to StatusDeletedRedBg
        ProfileStatus.INACTIVE -> StatusInactiveGrey to StatusInactiveGreyBg
    }
    StatusPill(label = status.label, fg = fg, bg = bg, modifier = modifier)
}

@Composable
fun AdStatusBadge(status: AdStatus, modifier: Modifier = Modifier) {
    val (fg, bg) = when (status) {
        AdStatus.ACTIVE -> StatusActiveGreen to StatusActiveGreenBg
        AdStatus.SUSPENDED -> StatusSuspendedOrange to StatusSuspendedOrangeBg
        AdStatus.DELETED -> StatusDeletedRed to StatusDeletedRedBg
        AdStatus.PENDING -> BharatGold to BharatSaffronLight
        AdStatus.EXPIRED -> StatusInactiveGrey to StatusInactiveGreyBg
    }
    StatusPill(label = status.label, fg = fg, bg = bg, modifier = modifier)
}

@Composable
fun StatusPill(
    label: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun VerifiedBusinessBadge(modifier: Modifier = Modifier) {
    Surface(
        color = VerifiedBlueBg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = "Verified Business",
                tint = VerifiedBlue,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Verified",
                color = VerifiedBlue,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun FeaturedBadge(modifier: Modifier = Modifier) {
    Surface(
        color = BharatSaffronLight,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Featured Listing",
                tint = BharatGold,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "FEATURED",
                color = BharatTextPrimary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AppFooterWithAdminLink(
    onOpenAdminLogin: () -> Unit,
    brandName: String = "DEAL FIX",
    brandLogoUri: String = "",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        Spacer(Modifier.size(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrandLogoAvatar(brandLogoUri = brandLogoUri, brandName = brandName, size = 28.dp)
            Text(
                text = brandName.ifBlank { "DEAL FIX" },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = "Buy | Sell | Services | Businesses Across India",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = onOpenAdminLogin,
            modifier = Modifier.testTag("footer_admin_login_button")
        ) {
            Icon(
                imageVector = Icons.Default.AdminPanelSettings,
                contentDescription = "Super Admin Login",
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("ADMIN LOGIN (/admin/login)")
        }
    }
}
