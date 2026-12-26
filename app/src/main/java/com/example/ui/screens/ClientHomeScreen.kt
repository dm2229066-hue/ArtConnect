package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ART_CATEGORIES
import com.example.data.model.ArtistProfile
import com.example.data.model.Artwork
import com.example.data.model.WishlistItem
import com.example.data.util.CommissionCalculator
import com.example.ui.components.BrandWordmark
import com.example.ui.components.EmptyGalleryState
import com.example.ui.components.GoldOutlineButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.LocalArtImage
import com.example.ui.components.LuxuryCard
import com.example.ui.components.NetworkArtImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack
import com.example.viewmodel.UiState

@Composable
fun ClientHomeScreen(
    artworksState: UiState<List<Artwork>>,
    artistsState: UiState<List<ArtistProfile>>,
    wishlist: List<WishlistItem>,
    cartCount: Int,
    unreadNotifications: Int,
    searchQuery: String,
    selectedCategory: String,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onExploreClick: () -> Unit,
    onCommissionClick: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenNotifications: () -> Unit,
    onArtworkClick: (Artwork) -> Unit,
    onArtistClick: (ArtistProfile) -> Unit,
    onToggleWishlist: (Artwork, String?) -> Unit
) {
    val wishlistMap = wishlist.associateBy { it.artworkId }
    val artworks = (artworksState as? UiState.Success)?.data.orEmpty()
    val artists = (artistsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandWordmark(showVerifiedTag = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifications > 0) {
                                    Badge(containerColor = LuxuryGold, contentColor = ObsidianBlack) {
                                        Text("$unreadNotifications")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = ChampagneGold)
                        }
                    }
                    IconButton(
                        onClick = onOpenCart,
                        modifier = Modifier.testTag("home_cart_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    Badge(containerColor = LuxuryGold, contentColor = ObsidianBlack) {
                                        Text("$cartCount")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.ShoppingCart, contentDescription = "Shopping cart", tint = ChampagneGold)
                        }
                    }
                }
            }
        }

        // Search bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search original art, artists, or city...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = LuxuryGold) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LuxuryGold,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        // Luxury Hero Banner with Dual Primary CTAs
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                LocalArtImage(
                    resId = R.drawable.img_hero_gallery,
                    contentDescription = "Curated Indian fine art gallery",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to ObsidianBlack.copy(alpha = 0.94f),
                                0.62f to ObsidianBlack.copy(alpha = 0.72f),
                                1.0f to ObsidianBlack.copy(alpha = 0.30f)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = GoldContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "PHYSICAL ORIGINAL ARTWORK ONLY",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Original Works &\nBespoke Portraits",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Handcrafted by Indian artists · Shipped safely via courier · Transparent 10% platform commission.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(0.85f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GoldPrimaryButton(
                            text = stringResource(R.string.explore_artwork),
                            icon = Icons.Outlined.Explore,
                            onClick = onExploreClick,
                            modifier = Modifier.weight(1f),
                            testTag = "hero_explore_button"
                        )
                        GoldOutlineButton(
                            text = "Custom Art",
                            icon = Icons.Outlined.Brush,
                            onClick = onCommissionClick,
                            modifier = Modifier.weight(1f),
                            testTag = "hero_commission_button"
                        )
                    }
                }
            }
        }

        // Popular Categories
        item {
            SectionHeader("Popular Categories", "Filter original physical listings")
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    CategoryChipItem("All", selectedCategory == "All") {
                        onCategorySelected("All")
                    }
                }
                items(ART_CATEGORIES) { category ->
                    CategoryChipItem(category, selectedCategory == category) {
                        onCategorySelected(category)
                        onExploreClick()
                    }
                }
            }
        }

        // Featured Artists
        item {
            SectionHeader("Featured Artists", "Verified & active independent studios", "See All", onExploreClick)
            Spacer(Modifier.height(8.dp))
            if (artists.isEmpty()) {
                LuxuryCard {
                    Text("No artist studios published yet", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Switch to a Fine Artist account in Profile or register a studio to appear here. ArtConnect never displays invented profiles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(artists.take(10), key = { it.userId }) { artist ->
                        ArtistHighlightCard(artist = artist, onClick = { onArtistClick(artist) })
                    }
                }
            }
        }

        // Original Artwork Marketplace / New Arrivals
        item {
            SectionHeader("Original Artwork Marketplace", "Recently listed physical pieces", "Explore", onExploreClick)
            Spacer(Modifier.height(8.dp))
            if (artworks.isEmpty()) {
                EmptyGalleryState(
                    title = "Gallery Awaiting First Originals",
                    subtitle = "No live paintings have been listed yet. Switch to an Artist role to publish authentic physical artwork.",
                    actionLabel = "Request Custom Art",
                    onAction = onCommissionClick
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(artworks.take(10), key = { it.id }) { artwork ->
                        val wishId = wishlistMap[artwork.id]?.id
                        ArtworkGalleryCard(
                            artwork = artwork,
                            wishlisted = wishId != null,
                            modifier = Modifier.width(236.dp),
                            onClick = { onArtworkClick(artwork) },
                            onToggleWishlist = { onToggleWishlist(artwork, wishId) }
                        )
                    }
                }
            }
        }

        // Custom Commission Banner
        item {
            Surface(
                onClick = onCommissionClick,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("commission_promo_banner")
            ) {
                Column {
                    LocalArtImage(
                        resId = R.drawable.img_commission_banner,
                        contentDescription = "Artist drawing a custom realistic portrait",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("BESPOKE COMMISSION STUDIO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Turn Memories Into Heirloom Art", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Upload reference photos, choose style & dimensions, track progress images, and approve before dispatch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Commission & courier trust banner
        item {
            IntegrationNoticeBanner(
                title = "Transparent Marketplace Standard",
                body = stringResource(R.string.commission_transparency_note) + " " + stringResource(R.string.physical_artwork_only)
            )
        }
    }
}

@Composable
fun CategoryChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = LuxuryGold,
            selectedLabelColor = ObsidianBlack,
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = LuxuryGold
        ),
        modifier = Modifier.testTag("category_chip_${label.lowercase().replace(" ", "_")}")
    )
}

@Composable
fun ArtistHighlightCard(artist: ArtistProfile, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(196.dp)
            .testTag("artist_card_${artist.userId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NetworkArtImage(
                    url = artist.photoUrl,
                    contentDescription = artist.studioName,
                    fallbackRes = R.drawable.ic_artconnect_mark,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = artist.studioName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (artist.verified) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Outlined.Verified, contentDescription = "Verified artist", tint = LuxuryGold, modifier = Modifier.size(14.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(artist.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = artist.bio.ifBlank { artist.categories.joinToString(" · ") },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Star, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        if (artist.reviewCount > 0) String.format("%.1f (%d)", artist.ratingAvg, artist.reviewCount) else "New",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
                StatusPill(
                    label = if (artist.availableForCommission) "Open" else "Busy",
                    statusKey = if (artist.availableForCommission) "AVAILABLE" else "PENDING"
                )
            }
        }
    }
}

@Composable
fun ArtworkGalleryCard(
    artwork: Artwork,
    wishlisted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("artwork_card_${artwork.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            ) {
                NetworkArtImage(
                    url = artwork.imageUrls.firstOrNull(),
                    contentDescription = artwork.title,
                    modifier = Modifier.matchParentSize()
                )
                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("wishlist_toggle_${artwork.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (wishlisted) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (wishlisted) "Remove from wishlist" else "Save to wishlist",
                            tint = if (wishlisted) LuxuryGold else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Box(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                    StatusPill(
                        label = if (artwork.stock == 1L) "1 of 1 Original" else "${artwork.stock} Left",
                        statusKey = artwork.status
                    )
                }
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(artwork.category, style = MaterialTheme.typography.labelSmall, color = ChampagneGold, maxLines = 1)
                Text(
                    artwork.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${artwork.artistName} · ${artwork.dimensions}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        CommissionCalculator.formatInr(artwork.priceInr),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = LuxuryGold
                    )
                    Text(
                        "+ ${CommissionCalculator.formatInr(artwork.shippingFeeInr)} ship",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
