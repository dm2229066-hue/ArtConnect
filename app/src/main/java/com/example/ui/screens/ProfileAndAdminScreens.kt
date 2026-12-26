package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AbuseReport
import com.example.data.model.AppNotification
import com.example.data.model.ArtistProfile
import com.example.data.model.OrderRecord
import com.example.data.model.PayoutRecord
import com.example.data.model.PayoutStatus
import com.example.data.model.ReportStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.util.CommissionCalculator
import com.example.ui.components.GoldOutlineButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.LuxuryCard
import com.example.ui.components.NetworkArtImage
import com.example.ui.components.PackagingGuidelinesCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    userEmail: String,
    isAdmin: Boolean,
    onSwitchRole: (UserRole) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val activeRole = if (userProfile?.role == UserRole.ARTIST.name) UserRole.ARTIST else UserRole.CLIENT
    val targetRole = if (activeRole == UserRole.ARTIST) UserRole.CLIENT else UserRole.ARTIST

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Account & Settings", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        item {
            LuxuryCard(goldBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NetworkArtImage(
                        url = userProfile?.photoUrl,
                        contentDescription = userProfile?.displayName ?: "Profile",
                        fallbackRes = R.drawable.ic_artconnect_mark,
                        modifier = Modifier.size(64.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(userProfile?.displayName ?: "ArtConnect Member", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                        if (userEmail.isNotBlank()) {
                            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        StatusPill(activeRole.label, if (activeRole == UserRole.ARTIST) "VERIFIED" else "AVAILABLE")
                    }
                }
            }
        }
        item {
            GoldPrimaryButton(
                text = "Switch to ${targetRole.label}",
                icon = Icons.Outlined.SwapHoriz,
                onClick = { onSwitchRole(targetRole) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "switch_role_button"
            )
        }
        item {
            GoldOutlineButton(
                text = "Notifications",
                icon = Icons.Outlined.Notifications,
                onClick = onOpenNotifications,
                modifier = Modifier.fillMaxWidth(),
                testTag = "profile_notifications_button"
            )
        }
        if (isAdmin) {
            item {
                GoldOutlineButton(
                    text = "Admin Console",
                    icon = Icons.Outlined.AdminPanelSettings,
                    onClick = onOpenAdmin,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "open_admin_console_button"
                )
            }
        }
        item {
            IntegrationNoticeBanner(
                title = "Backend Services & Setup Notes",
                body = "Google Sign-In and Cloud Firestore are active. Firebase Storage, FCM push delivery, Razorpay Cloud Functions webhooks, and Shiprocket API booking are provided in /functions and documented in README.md."
            )
        }
        item {
            PackagingGuidelinesCard()
        }
        item {
            Surface(
                onClick = onSignOut,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = CrimsonError)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.sign_out), style = MaterialTheme.typography.titleSmall, color = CrimsonError)
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                Text("Notifications", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
        }
        if (notifications.isEmpty()) {
            item {
                LuxuryCard {
                    Text("No notifications yet", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    Text("Updates on commissions, orders, shipping, messages, and payouts will appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(notifications, key = { it.id }) { n ->
                Surface(
                    onClick = { if (!n.read) onMarkRead(n.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (n.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, if (n.read) MaterialTheme.colorScheme.outlineVariant else LuxuryGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                        Spacer(Modifier.height(4.dp))
                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(
    artists: List<ArtistProfile>,
    orders: List<OrderRecord>,
    payouts: List<PayoutRecord>,
    reports: List<AbuseReport>,
    onBack: () -> Unit,
    onVerifyArtist: (String, Boolean) -> Unit,
    onSuspendArtist: (String, Boolean) -> Unit,
    onUpdatePayout: (String, PayoutStatus, String) -> Unit,
    onUpdateReport: (String, ReportStatus) -> Unit,
    onCreateCoupon: (String, Long, Long, Long) -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableStateOf("ARTISTS") }
    var showCouponDialog by remember { mutableStateOf(false) }

    val totalVolume = orders.filter { it.paymentStatus == "VERIFIED" }.sumOf { it.subtotalInr - it.discountInr }
    val totalCommission = orders.filter { it.paymentStatus == "VERIFIED" }.sumOf { it.platformCommissionInr }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                Text("Admin Console", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
            Text("Protected server-side by verified admin claim / Firestore rules", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                LuxuryCard(modifier = Modifier.weight(1f), goldBorder = true) {
                    Text("Verified GMV", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Text(CommissionCalculator.formatInr(totalVolume), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = LuxuryGold)
                }
                LuxuryCard(modifier = Modifier.weight(1f), goldBorder = true) {
                    Text("Platform Fee (10%)", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Text(CommissionCalculator.formatInr(totalCommission), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldSuccess)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = tab == "ARTISTS", onClick = { tab = "ARTISTS" }, label = { Text("Artists") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = ObsidianBlack))
                FilterChip(selected = tab == "PAYOUTS", onClick = { tab = "PAYOUTS" }, label = { Text("Payouts") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = ObsidianBlack))
                FilterChip(selected = tab == "REPORTS", onClick = { tab = "REPORTS" }, label = { Text("Reports") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = ObsidianBlack))
                FilterChip(selected = tab == "COUPONS", onClick = { tab = "COUPONS" }, label = { Text("Coupons") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = ObsidianBlack))
            }
        }

        when (tab) {
            "ARTISTS" -> {
                items(artists, key = { it.userId }) { artist ->
                    LuxuryCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(artist.studioName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    if (artist.verified) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Outlined.Verified, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(artist.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(if (artist.suspended) "Suspended" else if (artist.verified) "Verified" else "Unverified", if (artist.suspended) "CANCELLED" else if (artist.verified) "VERIFIED" else "PENDING")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onVerifyArtist(artist.userId, !artist.verified) }) {
                                Text(if (artist.verified) "Unverify" else "Verify Artist", color = LuxuryGold)
                            }
                            TextButton(onClick = { onSuspendArtist(artist.userId, !artist.suspended) }) {
                                Text(if (artist.suspended) "Reinstate" else "Suspend", color = CrimsonError)
                            }
                        }
                    }
                }
            }
            "PAYOUTS" -> {
                items(payouts, key = { it.id }) { p ->
                    LuxuryCard {
                        Text("${p.artistName} · ${CommissionCalculator.formatInr(p.amountInr)}", style = MaterialTheme.typography.titleSmall, color = LuxuryGold)
                        Text("${p.methodLabel}: ${p.accountReference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onUpdatePayout(p.id, PayoutStatus.APPROVED, "Verified by admin") }) { Text("Approve", color = ChampagneGold) }
                            TextButton(onClick = { onUpdatePayout(p.id, PayoutStatus.COMPLETED, "Settled via bank/UPI") }) { Text("Mark Paid", color = EmeraldSuccess) }
                            TextButton(onClick = { onUpdatePayout(p.id, PayoutStatus.REJECTED, "Needs verification") }) { Text("Reject", color = CrimsonError) }
                        }
                    }
                }
            }
            "REPORTS" -> {
                items(reports, key = { it.id }) { r ->
                    LuxuryCard {
                        Text("${r.targetType}: ${r.reason}", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                        if (r.details.isNotBlank()) Text(r.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onUpdateReport(r.id, ReportStatus.RESOLVED) }) { Text("Resolve", color = EmeraldSuccess) }
                            TextButton(onClick = { onUpdateReport(r.id, ReportStatus.DISMISSED) }) { Text("Dismiss", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
            "COUPONS" -> {
                item {
                    GoldPrimaryButton("Create New Coupon", onClick = { showCouponDialog = true }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (showCouponDialog) {
        var code by remember { mutableStateOf("") }
        var pct by remember { mutableStateOf("10") }
        var maxDisc by remember { mutableStateOf("500") }
        var minSub by remember { mutableStateOf("1000") }
        AlertDialog(
            onDismissRequest = { showCouponDialog = false },
            title = { Text("Create Promo Coupon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it.uppercase() }, label = { Text("CODE (A-Z, 0-9)") }, singleLine = true)
                    OutlinedTextField(pct, { pct = it.filter(Char::isDigit) }, label = { Text("Discount %") }, singleLine = true)
                    OutlinedTextField(maxDisc, { maxDisc = it.filter(Char::isDigit) }, label = { Text("Max Discount (₹)") }, singleLine = true)
                    OutlinedTextField(minSub, { minSub = it.filter(Char::isDigit) }, label = { Text("Min Subtotal (₹)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreateCoupon(code, pct.toLongOrNull() ?: 10L, maxDisc.toLongOrNull() ?: 500L, minSub.toLongOrNull() ?: 0L)
                    showCouponDialog = false
                }) { Text("Create", color = LuxuryGold) }
            },
            dismissButton = { TextButton(onClick = { showCouponDialog = false }) { Text("Cancel") } }
        )
    }
}
