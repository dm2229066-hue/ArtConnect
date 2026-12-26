package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.example.R
import com.example.data.model.ART_CATEGORIES
import com.example.data.model.ArtistProfile
import com.example.data.model.Artwork
import com.example.data.model.PortfolioItem
import com.example.data.model.ReportTargetType
import com.example.data.model.ReviewRecord
import com.example.data.model.WishlistItem
import com.example.data.util.CommissionCalculator
import com.example.ui.components.CommissionBreakdownCard
import com.example.ui.components.EmptyGalleryState
import com.example.ui.components.GoldOutlineButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.NetworkArtImage
import com.example.ui.components.PackagingGuidelinesCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack
import com.example.viewmodel.UiState
import kotlinx.coroutines.flow.Flow

@Composable
fun ExploreScreen(
    artworksState: UiState<List<Artwork>>,
    artistsState: UiState<List<ArtistProfile>>,
    wishlist: List<WishlistItem>,
    searchQuery: String,
    selectedCategory: String,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onArtworkClick: (Artwork) -> Unit,
    onArtistClick: (ArtistProfile) -> Unit,
    onToggleWishlist: (Artwork, String?) -> Unit
) {
    var mode by remember { mutableStateOf("ARTWORKS") }
    val wishlistMap = wishlist.associateBy { it.artworkId }
    val allArtworks = (artworksState as? UiState.Success)?.data.orEmpty()
    val allArtists = (artistsState as? UiState.Success)?.data.orEmpty()

    val q = searchQuery.trim().lowercase()
    val filteredArtworks = allArtworks.filter { art ->
        val matchesCat = selectedCategory == "All" || art.category.equals(selectedCategory, ignoreCase = true)
        val matchesQ = q.isBlank() ||
            art.title.lowercase().contains(q) ||
            art.artistName.lowercase().contains(q) ||
            art.category.lowercase().contains(q) ||
            art.artistLocation.lowercase().contains(q)
        matchesCat && matchesQ
    }
    val filteredArtists = allArtists.filter { ar ->
        val matchesCat = selectedCategory == "All" || ar.categories.any { it.equals(selectedCategory, ignoreCase = true) }
        val matchesQ = q.isBlank() ||
            ar.studioName.lowercase().contains(q) ||
            ar.location.lowercase().contains(q) ||
            ar.categories.any { it.lowercase().contains(q) }
        matchesCat && matchesQ
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Explore Marketplace", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            Text("Original physical paintings, drawings & Indian studios", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search by title, artist, category, or city...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = LuxuryGold) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LuxuryGold,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth().testTag("explore_search_input")
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = mode == "ARTWORKS",
                    onClick = { mode = "ARTWORKS" },
                    label = { Text("Original Art (${filteredArtworks.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LuxuryGold,
                        selectedLabelColor = ObsidianBlack
                    ),
                    modifier = Modifier.testTag("explore_tab_artworks")
                )
                FilterChip(
                    selected = mode == "ARTISTS",
                    onClick = { mode = "ARTISTS" },
                    label = { Text("Artists (${filteredArtists.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LuxuryGold,
                        selectedLabelColor = ObsidianBlack
                    ),
                    modifier = Modifier.testTag("explore_tab_artists")
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { CategoryChipItem("All", selectedCategory == "All") { onCategorySelected("All") } }
                items(ART_CATEGORIES) { cat ->
                    CategoryChipItem(cat, selectedCategory == cat) { onCategorySelected(cat) }
                }
            }
        }

        if (mode == "ARTWORKS") {
            if (filteredArtworks.isEmpty()) {
                item {
                    EmptyGalleryState(
                        title = "No matching originals",
                        subtitle = "Try another category or clear your search filter. New artist listings appear here live from Firestore."
                    )
                }
            } else {
                items(filteredArtworks, key = { it.id }) { art ->
                    val wishId = wishlistMap[art.id]?.id
                    ArtworkGalleryCard(
                        artwork = art,
                        wishlisted = wishId != null,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onArtworkClick(art) },
                        onToggleWishlist = { onToggleWishlist(art, wishId) }
                    )
                }
            }
        } else {
            if (filteredArtists.isEmpty()) {
                item {
                    EmptyGalleryState(
                        title = "No artists found",
                        subtitle = "Registered fine artists matching your filter will appear here automatically."
                    )
                }
            } else {
                items(filteredArtists, key = { it.userId }) { artist ->
                    Surface(
                        onClick = { onArtistClick(artist) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            NetworkArtImage(
                                url = artist.photoUrl,
                                contentDescription = artist.studioName,
                                fallbackRes = R.drawable.ic_artconnect_mark,
                                modifier = Modifier.size(56.dp).clip(CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(artist.studioName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    if (artist.verified) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Outlined.Verified, contentDescription = "Verified", tint = LuxuryGold, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(artist.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(artist.categories.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            }
                            StatusPill(
                                label = if (artist.availableForCommission) "Open" else "Busy",
                                statusKey = if (artist.availableForCommission) "AVAILABLE" else "PENDING"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArtworkDetailScreen(
    artwork: Artwork,
    wishlisted: Boolean,
    wishlistId: String?,
    onBack: () -> Unit,
    onAddToCart: (Artwork) -> Unit,
    onBuyNow: (Artwork) -> Unit,
    onToggleWishlist: (Artwork, String?) -> Unit,
    onOpenArtist: (String) -> Unit,
    onReport: (ReportTargetType, String, String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showReportDialog by remember { mutableStateOf(false) }
    val breakdown = remember(artwork.priceInr, artwork.shippingFeeInr) {
        CommissionCalculator.calculate(artwork.priceInr, artwork.shippingFeeInr)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
                NetworkArtImage(
                    url = artwork.imageUrls.firstOrNull(),
                    contentDescription = artwork.title,
                    modifier = Modifier.matchParentSize()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("artwork_detail_back")) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(ObsidianBlack.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                        }
                    }
                    Row {
                        IconButton(onClick = { onToggleWishlist(artwork, wishlistId) }) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(ObsidianBlack.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (wishlisted) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Wishlist",
                                    tint = LuxuryGold
                                )
                            }
                        }
                        IconButton(onClick = { showReportDialog = true }) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(ObsidianBlack.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Flag, contentDescription = "Report listing", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(artwork.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    StatusPill(if (artwork.stock == 1L) "One-of-a-Kind" else "${artwork.stock} Available", artwork.status)
                }
                Text(artwork.title, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    CommissionCalculator.formatInr(artwork.priceInr),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = LuxuryGold
                )

                Surface(
                    onClick = { onOpenArtist(artwork.artistId) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Brush, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("By ${artwork.artistName}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            if (artwork.artistLocation.isNotBlank()) {
                                Text(artwork.artistLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text("View Studio", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                    }
                }

                LuxuryCard {
                    Text("Physical Specifications", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    Spacer(Modifier.height(8.dp))
                    SpecLine("Medium & Materials", artwork.medium)
                    SpecLine("Dimensions", artwork.dimensions)
                    SpecLine("Processing Time", "${artwork.processingDays} business days before dispatch")
                    SpecLine("Delivery Mode", "Physical artwork via insured courier")
                    if (artwork.shippingInfo.isNotBlank()) {
                        SpecLine("Shipping Note", artwork.shippingInfo)
                    }
                }

                LuxuryCard {
                    Text("Collector Notes", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        artwork.description.ifBlank { "Handcrafted original physical artwork signed by the artist." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                CommissionBreakdownCard(breakdown = breakdown)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GoldOutlineButton(
                        text = "Add to Cart",
                        icon = Icons.Outlined.ShoppingCart,
                        enabled = artwork.stock > 0L,
                        onClick = { onAddToCart(artwork) },
                        modifier = Modifier.weight(1f),
                        testTag = "detail_add_to_cart"
                    )
                    GoldPrimaryButton(
                        text = "Buy Now",
                        enabled = artwork.stock > 0L,
                        onClick = { onBuyNow(artwork) },
                        modifier = Modifier.weight(1f),
                        testTag = "detail_buy_now"
                    )
                }

                PackagingGuidelinesCard()
            }
        }
    }

    if (showReportDialog) {
        ReportDialog(
            title = "Report Artwork Listing",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onReport(ReportTargetType.ARTWORK, artwork.id, reason, details)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun ArtistDetailScreen(
    artist: ArtistProfile,
    artworks: List<Artwork>,
    reviews: List<ReviewRecord>,
    portfolioFlow: Flow<UiState<List<PortfolioItem>>>,
    onBack: () -> Unit,
    onRequestCommission: (ArtistProfile) -> Unit,
    onArtworkClick: (Artwork) -> Unit
) {
    BackHandler(onBack = onBack)
    val portfolioState by portfolioFlow.collectAsState(initial = UiState.Loading)
    val portfolio = (portfolioState as? UiState.Success)?.data.orEmpty()
    val artistArtworks = artworks.filter { it.artistId == artist.userId }
    val artistReviews = reviews.filter { it.artistId == artist.userId }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                Text("Artist Studio", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
            }
        }
        item {
            LuxuryCard(goldBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NetworkArtImage(
                        url = artist.photoUrl,
                        contentDescription = artist.studioName,
                        fallbackRes = R.drawable.ic_artconnect_mark,
                        modifier = Modifier.size(64.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(artist.studioName, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                            if (artist.verified) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Outlined.Verified, contentDescription = "Verified", tint = LuxuryGold, modifier = Modifier.size(18.dp))
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(artist.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(artist.bio.ifBlank { "Independent artist creating original physical work." }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusPill(if (artist.availableForCommission) "Accepting Commissions" else "Commission Waitlist", if (artist.availableForCommission) "AVAILABLE" else "PENDING")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Star, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (artist.reviewCount > 0) String.format("%.1f (%d)", artist.ratingAvg, artist.reviewCount) else "No reviews yet", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                GoldPrimaryButton(
                    text = "Request Custom Commission",
                    icon = Icons.Outlined.Brush,
                    onClick = { onRequestCommission(artist) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "artist_request_commission"
                )
            }
        }
        if (portfolio.isNotEmpty()) {
            item {
                SectionHeader("Portfolio Showcase")
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(portfolio, key = { it.id }) { p ->
                        LuxuryCard(modifier = Modifier.width(200.dp)) {
                            NetworkArtImage(
                                url = p.imageUrl,
                                contentDescription = p.title,
                                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(p.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(p.category, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                    }
                }
            }
        }
        item {
            SectionHeader("Available Originals (${artistArtworks.size})")
        }
        items(artistArtworks, key = { it.id }) { art ->
            ArtworkGalleryCard(
                artwork = art,
                wishlisted = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onArtworkClick(art) },
                onToggleWishlist = {}
            )
        }
        item {
            SectionHeader("Verified Reviews (${artistReviews.size})")
        }
        if (artistReviews.isEmpty()) {
            item {
                Text("No verified purchase reviews yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(artistReviews, key = { it.id }) { rev ->
                LuxuryCard {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(rev.clientName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("Verified Purchase", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                    }
                    Row(modifier = Modifier.padding(vertical = 4.dp)) {
                        repeat(rev.rating.toInt().coerceIn(1, 5)) {
                            Icon(Icons.Outlined.Star, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun ReportDialog(title: String, onDismiss: () -> Unit, onSubmit: (String, String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Additional details") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (reason.trim().length >= 3) onSubmit(reason, details) },
                enabled = reason.trim().length >= 3
            ) { Text("Submit Report", color = LuxuryGold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
