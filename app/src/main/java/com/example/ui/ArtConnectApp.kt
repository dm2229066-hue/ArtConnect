package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.ArtistProfile
import com.example.data.model.Artwork
import com.example.data.model.UserRole
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.OrdersRepository
import com.example.data.repository.signOutUser
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ArtistDashboardScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.ArtistEarningsScreen
import com.example.ui.screens.ArtistPortfolioScreen
import com.example.ui.screens.ArtworkDetailScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.ClientHomeScreen
import com.example.ui.screens.CommissionRequestScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrderChatScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RoleSelectionScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack
import com.example.viewmodel.ArtConnectViewModel
import com.example.viewmodel.UiState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val CLIENT_TABS = listOf(
    NavTab("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab("explore", "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavTab("wishlist", "Wishlist", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    NavTab("orders", "Orders", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    NavTab("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

private val ARTIST_TABS = listOf(
    NavTab("dashboard", "Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavTab("portfolio", "Portfolio", Icons.Rounded.Palette, Icons.Outlined.Palette),
    NavTab("orders", "Orders", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    NavTab("earnings", "Earnings", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavTab("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

private sealed interface SubRoute {
    data object None : SubRoute
    data class ArtworkDetail(val artwork: Artwork) : SubRoute
    data class ArtistDetail(val artist: ArtistProfile) : SubRoute
    data class CommissionForm(val preselectedArtistId: String?) : SubRoute
    data object Cart : SubRoute
    data object Notifications : SubRoute
    data object Admin : SubRoute
    data class Chat(val orderId: String, val title: String, val clientId: String, val artistId: String) : SubRoute
}

@Composable
fun AuthenticatedArtConnectHost(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val vm: ArtConnectViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                ArtConnectViewModel(
                    marketplaceRepo = MarketplaceRepository(db),
                    ordersRepo = OrdersRepository(db),
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    userDisplayName = user.displayName.orEmpty(),
                    userPhotoUrl = user.photoUrl?.toString().orEmpty()
                )
            }
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.feedbackMessage.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val userProfileState by vm.userProfileState.collectAsStateWithLifecycle()
    val artistsState by vm.artistsState.collectAsStateWithLifecycle()
    val myArtistProfileState by vm.myArtistProfileState.collectAsStateWithLifecycle()
    val availableArtworksState by vm.availableArtworksState.collectAsStateWithLifecycle()
    val myArtworksState by vm.myArtworksState.collectAsStateWithLifecycle()
    val myPortfolioState by vm.myPortfolioState.collectAsStateWithLifecycle()
    val wishlistState by vm.wishlistState.collectAsStateWithLifecycle()
    val cartState by vm.cartState.collectAsStateWithLifecycle()
    val addressesState by vm.addressesState.collectAsStateWithLifecycle()
    val clientCommissionsState by vm.clientCommissionsState.collectAsStateWithLifecycle()
    val artistCommissionsState by vm.artistCommissionsState.collectAsStateWithLifecycle()
    val clientOrdersState by vm.clientOrdersState.collectAsStateWithLifecycle()
    val artistOrdersState by vm.artistOrdersState.collectAsStateWithLifecycle()
    val clientShippingState by vm.clientShippingState.collectAsStateWithLifecycle()
    val artistShippingState by vm.artistShippingState.collectAsStateWithLifecycle()
    val reviewsState by vm.reviewsState.collectAsStateWithLifecycle()
    val payoutsState by vm.myPayoutsState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val couponsState by vm.couponsState.collectAsStateWithLifecycle()
    val adminReportsState by vm.adminReportsState.collectAsStateWithLifecycle()
    val adminOrdersState by vm.adminOrdersState.collectAsStateWithLifecycle()
    val adminPayoutsState by vm.adminPayoutsState.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val userProfile = (userProfileState as? UiState.Success)?.data
    val isLoadingProfile = userProfileState is UiState.Loading

    if (isLoadingProfile) {
        Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LuxuryGold, modifier = Modifier.size(36.dp))
        }
        return
    }

    if (userProfile == null) {
        RoleSelectionScreen(
            displayName = user.displayName.orEmpty(),
            isBusy = isBusy,
            onRoleChosen = { role -> vm.selectRole(role, user.displayName.orEmpty()) }
        )
        return
    }

    val isArtist = userProfile.role == UserRole.ARTIST.name
    val tabs = if (isArtist) ARTIST_TABS else CLIENT_TABS
    var currentTab by remember(isArtist) { mutableStateOf(tabs.first().route) }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }

    val artworks = (availableArtworksState as? UiState.Success)?.data.orEmpty()
    val artists = (artistsState as? UiState.Success)?.data.orEmpty()
    val myArtist = (myArtistProfileState as? UiState.Success)?.data
    val myArtworks = (myArtworksState as? UiState.Success)?.data.orEmpty()
    val myPortfolio = (myPortfolioState as? UiState.Success)?.data.orEmpty()
    val wishlist = (wishlistState as? UiState.Success)?.data.orEmpty()
    val cart = (cartState as? UiState.Success)?.data.orEmpty()
    val addresses = (addressesState as? UiState.Success)?.data.orEmpty()
    val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val coupons = (couponsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (subRoute is SubRoute.None) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    tabs.forEach { tab ->
                        val selected = currentTab == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab.route },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = LuxuryGold,
                                selectedTextColor = LuxuryGold,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = GoldContainer
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val sub = subRoute) {
                is SubRoute.ArtworkDetail -> {
                    val wish = wishlist.firstOrNull { it.artworkId == sub.artwork.id }
                    ArtworkDetailScreen(
                        artwork = sub.artwork,
                        wishlisted = wish != null,
                        wishlistId = wish?.id,
                        onBack = { subRoute = SubRoute.None },
                        onAddToCart = { vm.addToCart(it) },
                        onBuyNow = {
                            vm.addToCart(it)
                            subRoute = SubRoute.Cart
                        },
                        onToggleWishlist = { art, id -> vm.toggleWishlist(art, id) },
                        onOpenArtist = { artistId ->
                            val found = artists.firstOrNull { it.userId == artistId }
                            if (found != null) subRoute = SubRoute.ArtistDetail(found)
                        },
                        onReport = { type, id, reason, details ->
                            vm.submitReport(type, id, reason, details)
                        }
                    )
                }

                is SubRoute.ArtistDetail -> {
                    ArtistDetailScreen(
                        artist = sub.artist,
                        artworks = artworks,
                        reviews = reviews,
                        portfolioFlow = vm.observeArtistPortfolio(sub.artist.userId),
                        onBack = { subRoute = SubRoute.None },
                        onRequestCommission = { artist -> subRoute = SubRoute.CommissionForm(artist.userId) },
                        onArtworkClick = { art -> subRoute = SubRoute.ArtworkDetail(art) }
                    )
                }

                is SubRoute.CommissionForm -> {
                    CommissionRequestScreen(
                        artists = artists,
                        preselectedArtistId = sub.preselectedArtistId,
                        isBusy = isBusy,
                        onBack = { subRoute = SubRoute.None },
                        onSubmit = { aId, aName, cat, style, size, req, budget, date, policy, refs ->
                            vm.submitCommission(aId, aName, cat, style, size, req, budget, date, policy, refs) {
                                subRoute = SubRoute.None
                                currentTab = "orders"
                            }
                        }
                    )
                }

                is SubRoute.Cart -> {
                    CartCheckoutScreen(
                        cartItems = cart,
                        addresses = addresses,
                        coupons = coupons,
                        isBusy = isBusy,
                        onBack = { subRoute = SubRoute.None },
                        onUpdateQty = { id, qty -> vm.updateCartQuantity(id, qty) },
                        onRemove = { id -> vm.removeFromCart(id) },
                        onSaveAddress = { vm.saveAddress(it) },
                        onPlaceOrder = { items, addr, coupon ->
                            vm.placeOrderFromCart(items, addr, coupon) {
                                subRoute = SubRoute.None
                                currentTab = "orders"
                            }
                        }
                    )
                }

                is SubRoute.Notifications -> {
                    NotificationsScreen(
                        notifications = notifications,
                        onBack = { subRoute = SubRoute.None },
                        onMarkRead = { vm.markNotificationRead(it) }
                    )
                }

                is SubRoute.Admin -> {
                    AdminDashboardScreen(
                        artists = artists,
                        orders = (adminOrdersState as? UiState.Success)?.data.orEmpty(),
                        payouts = (adminPayoutsState as? UiState.Success)?.data.orEmpty(),
                        reports = (adminReportsState as? UiState.Success)?.data.orEmpty(),
                        onBack = { subRoute = SubRoute.None },
                        onVerifyArtist = { id, v -> vm.adminVerifyArtist(id, v) },
                        onSuspendArtist = { id, s -> vm.adminSuspendArtist(id, s) },
                        onUpdatePayout = { id, st, note -> vm.adminUpdatePayout(id, st, note) },
                        onUpdateReport = { id, st -> vm.adminUpdateReport(id, st) },
                        onCreateCoupon = { code, pct, max, min -> vm.adminCreateCoupon(code, pct, max, min) }
                    )
                }

                is SubRoute.Chat -> {
                    OrderChatScreen(
                        orderId = sub.orderId,
                        title = sub.title,
                        clientId = sub.clientId,
                        artistId = sub.artistId,
                        currentUserId = vm.currentUserId,
                        messagesFlow = vm.observeOrderMessages(sub.orderId),
                        onBack = { subRoute = SubRoute.None },
                        onSend = { text, img ->
                            vm.sendChatMessage(sub.orderId, sub.clientId, sub.artistId, text, img)
                        }
                    )
                }

                SubRoute.None -> {
                    when (currentTab) {
                        "home" -> ClientHomeScreen(
                            artworksState = availableArtworksState,
                            artistsState = artistsState,
                            wishlist = wishlist,
                            cartCount = cart.size,
                            unreadNotifications = unreadCount,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            onSearchChange = { vm.setSearchQuery(it) },
                            onCategorySelected = { vm.setSelectedCategory(it) },
                            onExploreClick = { currentTab = "explore" },
                            onCommissionClick = { subRoute = SubRoute.CommissionForm(null) },
                            onOpenCart = { subRoute = SubRoute.Cart },
                            onOpenNotifications = { subRoute = SubRoute.Notifications },
                            onArtworkClick = { subRoute = SubRoute.ArtworkDetail(it) },
                            onArtistClick = { subRoute = SubRoute.ArtistDetail(it) },
                            onToggleWishlist = { art, id -> vm.toggleWishlist(art, id) }
                        )

                        "explore" -> ExploreScreen(
                            artworksState = availableArtworksState,
                            artistsState = artistsState,
                            wishlist = wishlist,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            onSearchChange = { vm.setSearchQuery(it) },
                            onCategorySelected = { vm.setSelectedCategory(it) },
                            onArtworkClick = { subRoute = SubRoute.ArtworkDetail(it) },
                            onArtistClick = { subRoute = SubRoute.ArtistDetail(it) },
                            onToggleWishlist = { art, id -> vm.toggleWishlist(art, id) }
                        )

                        "wishlist" -> WishlistScreen(
                            items = wishlist,
                            onExploreClick = { currentTab = "explore" },
                            onRemove = { item ->
                                val dummy = Artwork(id = item.artworkId)
                                vm.toggleWishlist(dummy, item.id)
                            },
                            onOpenArtworkId = { artId ->
                                artworks.firstOrNull { it.id == artId }?.let {
                                    subRoute = SubRoute.ArtworkDetail(it)
                                }
                            }
                        )

                        "dashboard" -> ArtistDashboardScreen(
                            artistProfile = myArtist,
                            myArtworks = myArtworks,
                            orders = (artistOrdersState as? UiState.Success)?.data.orEmpty(),
                            commissions = (artistCommissionsState as? UiState.Success)?.data.orEmpty(),
                            onSaveProfile = { name, bio, loc, cats, avail ->
                                vm.saveArtistProfile(name, bio, loc, cats, avail)
                            },
                            onGoToPortfolio = { currentTab = "portfolio" },
                            onGoToOrders = { currentTab = "orders" },
                            onGoToEarnings = { currentTab = "earnings" }
                        )

                        "portfolio" -> ArtistPortfolioScreen(
                            artistProfile = myArtist,
                            myArtworks = myArtworks,
                            portfolioItems = myPortfolio,
                            onCreateArtwork = { title, desc, cat, med, dims, shipInfo, price, shipFee, stock, days, aName, imgs ->
                                vm.createArtworkListing(
                                    aName, myArtist?.location.orEmpty(), title, desc, cat, med,
                                    dims, price, shipFee, stock, days, shipInfo, imgs
                                )
                            },
                            onUpdateArtworkStatus = { id, stock, status -> vm.updateArtworkStatus(id, stock, status) },
                            onAddPortfolioItem = { title, cat, url, notes -> vm.addPortfolioItem(title, cat, url, notes) }
                        )

                        "earnings" -> ArtistEarningsScreen(
                            artistName = myArtist?.studioName ?: userProfile.displayName,
                            orders = (artistOrdersState as? UiState.Success)?.data.orEmpty(),
                            payouts = (payoutsState as? UiState.Success)?.data.orEmpty(),
                            onRequestPayout = { amt, method, ref ->
                                vm.requestPayout(myArtist?.studioName ?: userProfile.displayName, amt, method, ref)
                            }
                        )

                        "orders" -> OrdersScreen(
                            isArtist = isArtist,
                            orders = if (isArtist) (artistOrdersState as? UiState.Success)?.data.orEmpty()
                            else (clientOrdersState as? UiState.Success)?.data.orEmpty(),
                            commissions = if (isArtist) (artistCommissionsState as? UiState.Success)?.data.orEmpty()
                            else (clientCommissionsState as? UiState.Success)?.data.orEmpty(),
                            shipments = if (isArtist) (artistShippingState as? UiState.Success)?.data.orEmpty()
                            else (clientShippingState as? UiState.Success)?.data.orEmpty(),
                            onOpenChat = { orderId, title, cId, aId ->
                                subRoute = SubRoute.Chat(orderId, title, cId, aId)
                            },
                            onUpdateOrderStatus = { id, status -> vm.updateOrderStatus(id, status) },
                            onSaveShipping = { order, pickup, wt, dims, courier, tid, turl, date, st ->
                                vm.saveManualShipping(order, pickup, wt, dims, courier, tid, turl, date, st)
                            },
                            onArtistRespondCommission = { reqId, st, price, ship ->
                                vm.artistRespondCommission(reqId, st, price, ship)
                            },
                            onClientRespondCommission = { reqId, st, used ->
                                vm.clientRespondCommission(reqId, st, used)
                            },
                            onSubmitReview = { order, rating, comment ->
                                vm.submitReview(order, rating, comment)
                            },
                            onRequestRefund = { order, reason ->
                                vm.requestRefund(order, reason)
                            }
                        )

                        "profile" -> ProfileScreen(
                            userProfile = userProfile,
                            userEmail = vm.userEmail,
                            isAdmin = vm.isAdmin,
                            onSwitchRole = { role -> vm.selectRole(role, userProfile.displayName) },
                            onOpenNotifications = { subRoute = SubRoute.Notifications },
                            onOpenAdmin = { subRoute = SubRoute.Admin },
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }
}
