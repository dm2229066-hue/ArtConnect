package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AbuseReport
import com.example.data.model.AppNotification
import com.example.data.model.ArtistProfile
import com.example.data.model.Artwork
import com.example.data.model.ArtworkStatus
import com.example.data.model.CartItem
import com.example.data.model.ChatMessage
import com.example.data.model.CommissionRequest
import com.example.data.model.CouponRecord
import com.example.data.model.DeliveryAddress
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PayoutRecord
import com.example.data.model.PayoutStatus
import com.example.data.model.PortfolioItem
import com.example.data.model.ReportStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.ReviewRecord
import com.example.data.model.ShippingRecord
import com.example.data.model.ShippingStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WishlistItem
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.OrdersRepository
import com.example.data.repository.isAdminEmailVerified
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class ArtConnectViewModel(
    private val marketplaceRepo: MarketplaceRepository,
    private val ordersRepo: OrdersRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String,
    val userPhotoUrl: String
) : ViewModel() {

    val isAdmin: Boolean = isAdminEmailVerified()

    private val _feedbackMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedbackMessage = _feedbackMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("ArtConnectVM", "Failed observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Unable to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        marketplaceRepo.observeUserProfile(currentUserId).asUiState("profile")

    val artistsState: StateFlow<UiState<List<ArtistProfile>>> =
        marketplaceRepo.observeArtists(currentUserId).asUiState("artists")

    val myArtistProfileState: StateFlow<UiState<ArtistProfile?>> =
        marketplaceRepo.observeMyArtistProfile(currentUserId).asUiState("artist studio")

    val availableArtworksState: StateFlow<UiState<List<Artwork>>> =
        marketplaceRepo.observeAvailableArtworks(currentUserId).asUiState("artworks")

    val myArtworksState: StateFlow<UiState<List<Artwork>>> =
        marketplaceRepo.observeArtistArtworks(currentUserId).asUiState("my artworks")

    val myPortfolioState: StateFlow<UiState<List<PortfolioItem>>> =
        marketplaceRepo.observePortfolio(currentUserId).asUiState("portfolio")

    val wishlistState: StateFlow<UiState<List<WishlistItem>>> =
        marketplaceRepo.observeWishlist(currentUserId).asUiState("wishlist")

    val cartState: StateFlow<UiState<List<CartItem>>> =
        marketplaceRepo.observeCart(currentUserId).asUiState("cart")

    val addressesState: StateFlow<UiState<List<DeliveryAddress>>> =
        marketplaceRepo.observeAddresses(currentUserId).asUiState("addresses")

    val clientCommissionsState: StateFlow<UiState<List<CommissionRequest>>> =
        ordersRepo.observeClientCommissions(currentUserId).asUiState("commission requests")

    val artistCommissionsState: StateFlow<UiState<List<CommissionRequest>>> =
        ordersRepo.observeArtistCommissions(currentUserId).asUiState("incoming commissions")

    val clientOrdersState: StateFlow<UiState<List<OrderRecord>>> =
        ordersRepo.observeClientOrders(currentUserId).asUiState("orders")

    val artistOrdersState: StateFlow<UiState<List<OrderRecord>>> =
        ordersRepo.observeArtistOrders(currentUserId).asUiState("studio orders")

    val clientShippingState: StateFlow<UiState<List<ShippingRecord>>> =
        ordersRepo.observeShippingForClient(currentUserId).asUiState("shipments")

    val artistShippingState: StateFlow<UiState<List<ShippingRecord>>> =
        ordersRepo.observeShippingForArtist(currentUserId).asUiState("dispatches")

    val reviewsState: StateFlow<UiState<List<ReviewRecord>>> =
        ordersRepo.observeVisibleReviews(currentUserId).asUiState("reviews")

    val myPayoutsState: StateFlow<UiState<List<PayoutRecord>>> =
        ordersRepo.observeArtistPayouts(currentUserId).asUiState("payouts")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        ordersRepo.observeNotifications(currentUserId).asUiState("notifications")

    val couponsState: StateFlow<UiState<List<CouponRecord>>> =
        ordersRepo.observeActiveCoupons(currentUserId).asUiState("coupons")

    val adminReportsState: StateFlow<UiState<List<AbuseReport>>> =
        if (isAdmin) ordersRepo.observeAllReportsForAdmin(currentUserId).asUiState("reports")
        else MutableStateFlow(UiState.Success(emptyList()))

    val adminOrdersState: StateFlow<UiState<List<OrderRecord>>> =
        if (isAdmin) ordersRepo.observeAllOrdersForAdmin(currentUserId).asUiState("all orders")
        else MutableStateFlow(UiState.Success(emptyList()))

    val adminPayoutsState: StateFlow<UiState<List<PayoutRecord>>> =
        if (isAdmin) ordersRepo.observeAllPayoutsForAdmin(currentUserId).asUiState("all payouts")
        else MutableStateFlow(UiState.Success(emptyList()))

    fun observeOrderMessages(orderId: String): Flow<UiState<List<ChatMessage>>> =
        ordersRepo.observeMessages(orderId, currentUserId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(UiState.Error((fe ?: error).localizedMessage ?: "Unable to load messages"))
            }

    fun observeArtistPortfolio(artistId: String): Flow<UiState<List<PortfolioItem>>> =
        marketplaceRepo.observePortfolio(artistId)
            .map<List<PortfolioItem>, UiState<List<PortfolioItem>>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(UiState.Error((fe ?: error).localizedMessage ?: "Unable to load portfolio"))
            }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<*>, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = block()
                result.onSuccess {
                    if (successMessage.isNotBlank()) _feedbackMessage.tryEmit(successMessage)
                    onSuccess()
                }.onFailure { err ->
                    _feedbackMessage.tryEmit(err.localizedMessage ?: "Operation failed. Please check your details.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun selectRole(role: UserRole, customName: String = userDisplayName) {
        runMutation(
            successMessage = if (role == UserRole.ARTIST) "Artist account activated." else "Collector account activated.",
            block = {
                marketplaceRepo.createOrUpdateUserProfile(role, customName, userEmail, userPhotoUrl)
            }
        )
    }

    fun saveArtistProfile(
        studioName: String,
        bio: String,
        location: String,
        categories: List<String>,
        availableForCommission: Boolean,
        photoUrl: String = userPhotoUrl,
        coverUrl: String = "",
        onDone: () -> Unit = {}
    ) {
        runMutation(
            successMessage = "Studio profile saved.",
            block = {
                marketplaceRepo.saveArtistProfile(studioName, bio, location, categories, availableForCommission, photoUrl, coverUrl)
            },
            onSuccess = onDone
        )
    }

    fun createArtworkListing(
        artistName: String,
        artistLocation: String,
        title: String,
        description: String,
        category: String,
        medium: String,
        dimensions: String,
        priceInr: Long,
        shippingFeeInr: Long,
        stock: Long,
        processingDays: Long,
        shippingInfo: String,
        imageUrls: List<String>,
        onDone: () -> Unit = {}
    ) {
        runMutation(
            successMessage = "Original artwork published to marketplace.",
            block = {
                marketplaceRepo.createArtwork(
                    artistName, artistLocation, title, description, category,
                    medium, dimensions, priceInr, shippingFeeInr, stock,
                    processingDays, shippingInfo, imageUrls
                )
            },
            onSuccess = onDone
        )
    }

    fun updateArtworkStatus(artworkId: String, stock: Long, status: ArtworkStatus) {
        runMutation(
            successMessage = "Artwork availability updated.",
            block = { marketplaceRepo.updateArtworkStockAndStatus(artworkId, stock, status) }
        )
    }

    fun addPortfolioItem(title: String, category: String, imageUrl: String, notes: String, onDone: () -> Unit = {}) {
        runMutation(
            successMessage = "Portfolio piece added.",
            block = { marketplaceRepo.addPortfolioItem(title, category, imageUrl, notes) },
            onSuccess = onDone
        )
    }

    fun toggleWishlist(artwork: Artwork, existingId: String?) {
        val msg = if (existingId == null) "Saved to wishlist." else "Removed from wishlist."
        runMutation(msg, block = { marketplaceRepo.toggleWishlist(artwork, existingId) })
    }

    fun addToCart(artwork: Artwork) {
        runMutation("Added to cart.", block = { marketplaceRepo.addToCart(artwork) })
    }

    fun updateCartQuantity(itemId: String, quantity: Long) {
        runMutation("", block = { marketplaceRepo.updateCartQuantity(itemId, quantity) })
    }

    fun removeFromCart(itemId: String) {
        runMutation("Removed from cart.", block = { marketplaceRepo.removeFromCart(itemId) })
    }

    fun saveAddress(address: DeliveryAddress, onDone: () -> Unit = {}) {
        runMutation("Delivery address saved.", block = { marketplaceRepo.saveAddress(address) }, onSuccess = onDone)
    }

    fun deleteAddress(addressId: String) {
        runMutation("Address deleted.", block = { marketplaceRepo.deleteAddress(addressId) })
    }

    fun placeOrderFromCart(
        items: List<CartItem>,
        address: DeliveryAddress,
        coupon: CouponRecord?,
        onDone: () -> Unit = {}
    ) {
        val clientName = (userProfileState.value as? UiState.Success)?.data?.displayName ?: userDisplayName
        runMutation(
            successMessage = "Order created in Payment Pending status. Complete backend Razorpay verification to confirm.",
            block = { ordersRepo.placeOrderFromCart(items, clientName, address, coupon, taxPct = 0L) },
            onSuccess = onDone
        )
    }

    fun submitCommission(
        artistId: String,
        artistName: String,
        category: String,
        style: String,
        size: String,
        requirements: String,
        budgetInr: Long,
        expectedDeliveryDate: String,
        revisionPolicy: String,
        referenceImageUrls: List<String>,
        onDone: () -> Unit = {}
    ) {
        val clientName = (userProfileState.value as? UiState.Success)?.data?.displayName ?: userDisplayName
        runMutation(
            successMessage = "Custom commission request sent to $artistName.",
            block = {
                ordersRepo.createCommissionRequest(
                    clientName, artistId, artistName, category, style, size,
                    requirements, budgetInr, expectedDeliveryDate, revisionPolicy, referenceImageUrls
                )
            },
            onSuccess = onDone
        )
    }

    fun artistRespondCommission(
        requestId: String,
        status: OrderStatus,
        proposedPriceInr: Long? = null,
        shippingFeeInr: Long? = null,
        expectedDeliveryDate: String? = null,
        progressImageUrls: List<String>? = null,
        finalImageUrls: List<String>? = null
    ) {
        runMutation(
            successMessage = "Commission updated to ${status.label}.",
            block = {
                ordersRepo.artistUpdateCommission(
                    requestId, status, proposedPriceInr, shippingFeeInr,
                    expectedDeliveryDate, progressImageUrls, finalImageUrls
                )
            }
        )
    }

    fun clientRespondCommission(requestId: String, status: OrderStatus, revisionsUsed: Long? = null) {
        runMutation(
            successMessage = "Commission updated to ${status.label}.",
            block = { ordersRepo.clientUpdateCommission(requestId, status, revisionsUsed) }
        )
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        runMutation(
            successMessage = "Order marked as ${status.label}.",
            block = { ordersRepo.updateOrderStatus(orderId, status) }
        )
    }

    fun sendChatMessage(orderId: String, clientId: String, artistId: String, text: String, imageUrl: String = "", onDone: () -> Unit = {}) {
        val senderName = (userProfileState.value as? UiState.Success)?.data?.displayName ?: userDisplayName
        runMutation(
            successMessage = "",
            block = { ordersRepo.sendMessage(orderId, senderName, clientId, artistId, text, imageUrl) },
            onSuccess = onDone
        )
    }

    fun saveManualShipping(
        order: OrderRecord,
        pickupAddress: String,
        weightKg: Double,
        dimensionsCm: String,
        courierCompany: String,
        trackingId: String,
        trackingUrl: String,
        dispatchDate: String,
        status: ShippingStatus,
        onDone: () -> Unit = {}
    ) {
        runMutation(
            successMessage = "Courier shipping details saved.",
            block = {
                ordersRepo.upsertManualShipping(
                    order, pickupAddress, weightKg, dimensionsCm, courierCompany,
                    trackingId, trackingUrl, dispatchDate, status
                )
            },
            onSuccess = onDone
        )
    }

    fun submitReview(order: OrderRecord, rating: Long, comment: String, onDone: () -> Unit = {}) {
        runMutation(
            successMessage = "Verified review published.",
            block = { ordersRepo.submitVerifiedReview(order, rating, comment) },
            onSuccess = onDone
        )
    }

    fun requestPayout(artistName: String, amountInr: Long, methodLabel: String, accountRef: String, onDone: () -> Unit = {}) {
        runMutation(
            successMessage = "Payout request submitted for verification.",
            block = { ordersRepo.requestPayout(artistName, amountInr, methodLabel, accountRef) },
            onSuccess = onDone
        )
    }

    fun submitReport(targetType: ReportTargetType, targetId: String, reason: String, details: String, onDone: () -> Unit = {}) {
        runMutation(
            successMessage = "Report submitted for admin review.",
            block = { ordersRepo.submitReport(targetType, targetId, reason, details) },
            onSuccess = onDone
        )
    }

    fun requestRefund(order: OrderRecord, reason: String, onDone: () -> Unit = {}) {
        runMutation(
            successMessage = "Refund request submitted.",
            block = { ordersRepo.requestRefund(order, reason) },
            onSuccess = onDone
        )
    }

    fun markNotificationRead(id: String) {
        runMutation("", block = { ordersRepo.markNotificationRead(id) })
    }

    fun adminVerifyArtist(artistId: String, verified: Boolean) {
        runMutation(
            successMessage = if (verified) "Artist verified." else "Verification removed.",
            block = { ordersRepo.adminVerifyArtist(artistId, verified) }
        )
    }

    fun adminSuspendArtist(artistId: String, suspended: Boolean) {
        runMutation(
            successMessage = if (suspended) "Artist account suspended." else "Artist account reinstated.",
            block = { ordersRepo.adminToggleArtistSuspended(artistId, suspended) }
        )
    }

    fun adminCreateCoupon(code: String, discountPct: Long, maxDiscountInr: Long, minSubtotalInr: Long, onDone: () -> Unit = {}) {
        runMutation(
            successMessage = "Coupon $code created.",
            block = { ordersRepo.adminCreateCoupon(code, discountPct, maxDiscountInr, minSubtotalInr) },
            onSuccess = onDone
        )
    }

    fun adminUpdatePayout(payoutId: String, status: PayoutStatus, note: String) {
        runMutation(
            successMessage = "Payout marked ${status.label}.",
            block = { ordersRepo.adminUpdatePayoutStatus(payoutId, status, note) }
        )
    }

    fun adminUpdateReport(reportId: String, status: ReportStatus) {
        runMutation(
            successMessage = "Report marked ${status.label}.",
            block = { ordersRepo.adminUpdateReportStatus(reportId, status) }
        )
    }

    fun emitFeedback(msg: String) {
        _feedbackMessage.tryEmit(msg)
    }
}
