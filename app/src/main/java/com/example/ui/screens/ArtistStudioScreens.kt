package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ART_CATEGORIES
import com.example.data.model.ArtistProfile
import com.example.data.model.Artwork
import com.example.data.model.ArtworkStatus
import com.example.data.model.CommissionRequest
import com.example.data.model.OrderRecord
import com.example.data.model.PayoutRecord
import com.example.data.model.PayoutStatus
import com.example.data.model.PortfolioItem
import com.example.data.model.safeEnum
import com.example.data.util.CommissionCalculator
import com.example.ui.components.EmptyGalleryState
import com.example.ui.components.GoldOutlineButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.LuxuryCard
import com.example.ui.components.NetworkArtImage
import com.example.ui.components.PackagingGuidelinesCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack

@Composable
fun ArtistDashboardScreen(
    artistProfile: ArtistProfile?,
    myArtworks: List<Artwork>,
    orders: List<OrderRecord>,
    commissions: List<CommissionRequest>,
    onSaveProfile: (studioName: String, bio: String, location: String, categories: List<String>, available: Boolean) -> Unit,
    onGoToPortfolio: () -> Unit,
    onGoToOrders: () -> Unit,
    onGoToEarnings: () -> Unit
) {
    var showEditProfile by remember { mutableStateOf(false) }
    val pendingCommissions = commissions.count { it.status == "PENDING" }
    val activeOrders = orders.count { it.status !in listOf("COMPLETED", "CANCELLED") }
    val completedOrders = orders.count { it.status in listOf("DELIVERED", "COMPLETED") }
    val verifiedSales = orders.filter { it.paymentStatus == "VERIFIED" }.sumOf { it.subtotalInr }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Artist Studio", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            Text("Manage listings, custom commissions & courier shipments", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (artistProfile == null) {
            item {
                LuxuryCard(goldBorder = true) {
                    Text("Complete Your Artist Profile", style = MaterialTheme.typography.headlineSmall, color = ChampagneGold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Create your verified-ready studio profile to appear in the marketplace, list physical originals, and receive custom commission requests.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    GoldPrimaryButton(
                        text = "Create Studio Profile",
                        icon = Icons.Outlined.Brush,
                        onClick = { showEditProfile = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "create_studio_profile_button"
                    )
                }
            }
        } else {
            item {
                LuxuryCard(goldBorder = true) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(artistProfile.studioName, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                                if (artistProfile.verified) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Outlined.Verified, contentDescription = "Verified studio", tint = LuxuryGold, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(artistProfile.location, style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                        }
                        StatusPill(
                            if (artistProfile.availableForCommission) "Open" else "Paused",
                            if (artistProfile.availableForCommission) "AVAILABLE" else "PENDING"
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(artistProfile.bio.ifBlank { "Add a short bio to introduce your medium and story." }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    GoldOutlineButton(
                        text = "Edit Studio Profile",
                        onClick = { showEditProfile = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "edit_studio_profile_button"
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile("Active Listings", "${myArtworks.count { it.status == "AVAILABLE" }}", Modifier.weight(1f))
                StatTile("New Commissions", "$pendingCommissions", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile("Active Orders", "$activeOrders", Modifier.weight(1f))
                StatTile("Verified Sales", CommissionCalculator.formatInr(verifiedSales), Modifier.weight(1f))
            }
        }

        item {
            SectionHeader("Quick Actions")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GoldPrimaryButton("List Artwork", icon = Icons.Outlined.Add, onClick = onGoToPortfolio, modifier = Modifier.weight(1f))
                GoldOutlineButton("Orders ($activeOrders)", onClick = onGoToOrders, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            GoldOutlineButton("View Earnings ($completedOrders delivered)", icon = Icons.Outlined.AccountBalanceWallet, onClick = onGoToEarnings, modifier = Modifier.fillMaxWidth())
        }

        item {
            PackagingGuidelinesCard()
        }
    }

    if (showEditProfile) {
        ArtistProfileDialog(
            existing = artistProfile,
            onDismiss = { showEditProfile = false },
            onSave = { name, bio, loc, cats, avail ->
                onSaveProfile(name, bio, loc, cats, avail)
                showEditProfile = false
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    LuxuryCard(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = LuxuryGold)
    }
}

@Composable
private fun ArtistProfileDialog(
    existing: ArtistProfile?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<String>, Boolean) -> Unit
) {
    var studioName by remember { mutableStateOf(existing?.studioName ?: "") }
    var bio by remember { mutableStateOf(existing?.bio ?: "") }
    var location by remember { mutableStateOf(existing?.location ?: "") }
    var selectedCats by remember { mutableStateOf(existing?.categories?.toSet() ?: setOf("Oil Painting")) }
    var available by remember { mutableStateOf(existing?.availableForCommission ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Artist Studio Profile") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(studioName, { studioName = it }, label = { Text("Studio / Artist Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(location, { location = it }, label = { Text("City, India*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(bio, { bio = it }, label = { Text("Bio & Artistic Practice") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
                item {
                    Text("Specialties", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ART_CATEGORIES) { cat ->
                            val picked = selectedCats.contains(cat)
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedCats = if (picked) selectedCats - cat else selectedCats + cat
                                },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = ObsidianBlack)
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Accepting Custom Commissions")
                        Switch(
                            checked = available,
                            onCheckedChange = { available = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = LuxuryGold)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(studioName, bio, location, selectedCats.toList().ifEmpty { listOf("Custom Artwork") }, available) },
                enabled = studioName.trim().length >= 2 && location.trim().length >= 2
            ) { Text("Save Profile", color = LuxuryGold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ArtistPortfolioScreen(
    artistProfile: ArtistProfile?,
    myArtworks: List<Artwork>,
    portfolioItems: List<PortfolioItem>,
    onCreateArtwork: (String, String, String, String, String, String, Long, Long, Long, Long, String, List<String>) -> Unit,
    onUpdateArtworkStatus: (String, Long, ArtworkStatus) -> Unit,
    onAddPortfolioItem: (String, String, String, String) -> Unit
) {
    var tab by remember { mutableStateOf("LISTINGS") }
    var showAddArtwork by remember { mutableStateOf(false) }
    var showAddPortfolio by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("Portfolio & Shop", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                    Text("Physical original listings and showcase works", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = tab == "LISTINGS",
                    onClick = { tab = "LISTINGS" },
                    label = { Text("For Sale (${myArtworks.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = ObsidianBlack)
                )
                FilterChip(
                    selected = tab == "PORTFOLIO",
                    onClick = { tab = "PORTFOLIO" },
                    label = { Text("Portfolio (${portfolioItems.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = ObsidianBlack)
                )
            }
            Spacer(Modifier.height(10.dp))
            GoldPrimaryButton(
                text = if (tab == "LISTINGS") "Publish Original Artwork" else "Add Portfolio Piece",
                icon = Icons.Outlined.Add,
                onClick = { if (tab == "LISTINGS") showAddArtwork = true else showAddPortfolio = true },
                modifier = Modifier.fillMaxWidth(),
                testTag = "artist_add_listing_button"
            )
        }

        if (tab == "LISTINGS") {
            if (myArtworks.isEmpty()) {
                item {
                    EmptyGalleryState(
                        title = "No Artwork Listed Yet",
                        subtitle = "Publish your first original physical painting or sketch for collectors across India."
                    )
                }
            } else {
                items(myArtworks, key = { it.id }) { art ->
                    LuxuryCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NetworkArtImage(
                                url = art.imageUrls.firstOrNull(),
                                contentDescription = art.title,
                                modifier = Modifier.size(76.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(art.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${art.category} · ${art.dimensions}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(CommissionCalculator.formatInr(art.priceInr) + " · Stock: ${art.stock}", style = MaterialTheme.typography.titleSmall, color = LuxuryGold)
                            }
                            StatusPill(safeEnum(art.status, ArtworkStatus.AVAILABLE).label, art.status)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onUpdateArtworkStatus(art.id, 0L, ArtworkStatus.SOLD) }) {
                                Text("Mark Sold", color = ChampagneGold)
                            }
                            TextButton(onClick = { onUpdateArtworkStatus(art.id, 1L, ArtworkStatus.AVAILABLE) }) {
                                Text("Mark Available", color = EmeraldSuccess)
                            }
                        }
                    }
                }
            }
        } else {
            if (portfolioItems.isEmpty()) {
                item {
                    EmptyGalleryState(
                        title = "No Portfolio Pieces",
                        subtitle = "Showcase your past sketches, portraits, and canvases to attract custom commissions."
                    )
                }
            } else {
                items(portfolioItems, key = { it.id }) { p ->
                    LuxuryCard {
                        NetworkArtImage(
                            url = p.imageUrl,
                            contentDescription = p.title,
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(p.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(p.category, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }
                }
            }
        }
    }

    if (showAddArtwork) {
        AddArtworkDialog(
            onDismiss = { showAddArtwork = false },
            onSave = { title, desc, cat, medium, dims, shipInfo, price, shipFee, stock, days, imageUrl ->
                val imgs = if (imageUrl.startsWith("https://")) listOf(imageUrl.trim()) else emptyList()
                onCreateArtwork(title, desc, cat, medium, dims, shipInfo, price, shipFee, stock, days, artistProfile?.studioName ?: "Artist Studio", imgs)
                showAddArtwork = false
            }
        )
    }

    if (showAddPortfolio) {
        AddPortfolioDialog(
            onDismiss = { showAddPortfolio = false },
            onSave = { title, cat, url, notes ->
                onAddPortfolioItem(title, cat, url, notes)
                showAddPortfolio = false
            }
        )
    }
}

@Composable
private fun AddArtworkDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Long, Long, Long, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("Oil Painting") }
    var medium by remember { mutableStateOf("Oil on stretched canvas") }
    var dims by remember { mutableStateOf("18 x 24 in") }
    var shipInfo by remember { mutableStateOf("Shipped flat in rigid protective box with corner guards.") }
    var price by remember { mutableStateOf("4500") }
    var shipFee by remember { mutableStateOf("450") }
    var stock by remember { mutableStateOf("1") }
    var days by remember { mutableStateOf("5") }
    var imageUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("List Original Artwork") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(title, { title = it }, label = { Text("Title*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ART_CATEGORIES) { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                        }
                    }
                }
                item { OutlinedTextField(medium, { medium = it }, label = { Text("Medium & Materials*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(dims, { dims = it }, label = { Text("Dimensions*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(price, { price = it.filter(Char::isDigit) }, label = { Text("Price (₹)*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(shipFee, { shipFee = it.filter(Char::isDigit) }, label = { Text("Courier Fee (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(stock, { stock = it.filter(Char::isDigit) }, label = { Text("Stock") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(days, { days = it.filter(Char::isDigit) }, label = { Text("Prep Days") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item { OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(shipInfo, { shipInfo = it }, label = { Text("Shipping Info") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("Artwork HTTPS Image URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            }
        },
        confirmButton = {
            val p = price.toLongOrNull() ?: 0L
            TextButton(
                onClick = {
                    onSave(title, desc, cat, medium, dims, shipInfo, p, shipFee.toLongOrNull() ?: 0L, stock.toLongOrNull() ?: 1L, days.toLongOrNull() ?: 5L, imageUrl)
                },
                enabled = title.trim().length >= 2 && p >= 100L
            ) { Text("Publish", color = LuxuryGold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddPortfolioDialog(onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("Pencil Sketch") }
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Portfolio Showcase") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Piece Title*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(cat, { cat = it }, label = { Text("Category*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(url, { url = it }, label = { Text("HTTPS Image URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Medium / Story") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, cat, url, notes) }, enabled = title.isNotBlank()) {
                Text("Add", color = LuxuryGold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ArtistEarningsScreen(
    artistName: String,
    orders: List<OrderRecord>,
    payouts: List<PayoutRecord>,
    onRequestPayout: (Long, String, String) -> Unit
) {
    var showPayoutDialog by remember { mutableStateOf(false) }

    val verifiedOrders = orders.filter { it.paymentStatus == "VERIFIED" }
    val totalArtworkSales = verifiedOrders.sumOf { it.subtotalInr - it.discountInr }
    val totalCommission = verifiedOrders.sumOf { it.platformCommissionInr }
    val totalArtistShare = verifiedOrders.sumOf { it.artistShareInr }
    val completedShare = verifiedOrders.filter { it.status in listOf("DELIVERED", "COMPLETED") }.sumOf { it.artistShareInr }
    val paidOrPendingPayouts = payouts.filter { it.status != "REJECTED" }.sumOf { it.amountInr }
    val availableBalance = (completedShare - paidOrPendingPayouts).coerceAtLeast(0L)
    val pendingBalance = (totalArtistShare - completedShare).coerceAtLeast(0L)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Earnings & Payouts", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            Text("Calculated strictly from verified orders · 10% platform commission", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            LuxuryCard(goldBorder = true) {
                Text("Available for Payout", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                Text(CommissionCalculator.formatInr(availableBalance), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = LuxuryGold)
                Spacer(Modifier.height(6.dp))
                Text("Pending until delivery confirmation: ${CommissionCalculator.formatInr(pendingBalance)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(
                    text = "Request Payout",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    enabled = availableBalance >= 100L,
                    onClick = { showPayoutDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "request_payout_button"
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile("Artwork Sales", CommissionCalculator.formatInr(totalArtworkSales), Modifier.weight(1f))
                StatTile("Artist Share (90%)", CommissionCalculator.formatInr(totalArtistShare), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile("Commission (10%)", CommissionCalculator.formatInr(totalCommission), Modifier.weight(1f))
                StatTile("Verified Orders", "${verifiedOrders.size}", Modifier.weight(1f))
            }
        }
        item {
            IntegrationNoticeBanner(
                title = "Payout Release Safeguard",
                body = "Earnings become eligible for payout only after backend payment verification and confirmed courier delivery. Never store full raw banking secrets in public records."
            )
        }
        item {
            SectionHeader("Payout History (${payouts.size})")
        }
        if (payouts.isEmpty()) {
            item {
                Text("No payout requests submitted yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(payouts, key = { it.id }) { p ->
                LuxuryCard {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(CommissionCalculator.formatInr(p.amountInr), style = MaterialTheme.typography.titleMedium, color = LuxuryGold)
                            Text("${p.methodLabel} · ${p.accountReference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(safeEnum(p.status, PayoutStatus.PENDING).label, p.status)
                    }
                    if (p.adminNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Note: ${p.adminNote}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                    }
                }
            }
        }
    }

    if (showPayoutDialog) {
        RequestPayoutDialog(
            maxAmount = availableBalance,
            onDismiss = { showPayoutDialog = false },
            onSubmit = { amount, method, ref ->
                onRequestPayout(amount, method, ref)
                showPayoutDialog = false
            }
        )
    }
}

@Composable
private fun RequestPayoutDialog(maxAmount: Long, onDismiss: () -> Unit, onSubmit: (Long, String, String) -> Unit) {
    var amount by remember { mutableStateOf(maxAmount.toString()) }
    var method by remember { mutableStateOf("UPI") }
    var reference by remember { mutableStateOf("") }
    val amt = amount.toLongOrNull() ?: 0L
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Artist Payout") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Amount (₹, max $maxAmount)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = method == "UPI", onClick = { method = "UPI" }, label = { Text("UPI") })
                    FilterChip(selected = method == "Bank NEFT/IMPS", onClick = { method = "Bank NEFT/IMPS" }, label = { Text("Bank") })
                }
                OutlinedTextField(reference, { reference = it }, label = { Text("UPI ID or Masked Account Ref*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(amt, method, reference) }, enabled = amt in 100L..maxAmount && reference.trim().length >= 4) {
                Text("Submit Request", color = LuxuryGold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
