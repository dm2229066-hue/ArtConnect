package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: String = UserRole.CLIENT.name,
    val suspended: Boolean = false,
    val fcmToken: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArtistProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studioName: String = "",
    val bio: String = "",
    val location: String = "",
    val photoUrl: String = "",
    val coverUrl: String = "",
    val categories: List<String> = emptyList(),
    val availableForCommission: Boolean = true,
    val verified: Boolean = false,
    val suspended: Boolean = false,
    val ratingAvg: Double = 0.0,
    val reviewCount: Long = 0L,
    val completedOrdersCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClientProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val city: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Artwork(
    @DocumentId val id: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val artistLocation: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val medium: String = "",
    val dimensions: String = "",
    val priceInr: Long = 0L,
    val shippingFeeInr: Long = 0L,
    val stock: Long = 1L,
    val status: String = ArtworkStatus.AVAILABLE.name,
    val processingDays: Long = 5L,
    val shippingInfo: String = "",
    val imageUrls: List<String> = emptyList(),
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PortfolioItem(
    @DocumentId val id: String = "",
    val artistId: String = "",
    val title: String = "",
    val category: String = "",
    val imageUrl: String = "",
    val notes: String = "",
    val visible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artworkId: String = "",
    val title: String = "",
    val artistName: String = "",
    val priceInr: Long = 0L,
    val imageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artworkId: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val title: String = "",
    val priceInr: Long = 0L,
    val shippingFeeInr: Long = 0L,
    val quantity: Long = 1L,
    val imageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val mobile: String = "",
    val houseNumber: String = "",
    val streetArea: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val instructions: String = "",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formattedSummary(): String =
        "$fullName · $houseNumber, $streetArea, $city, $state - $pinCode ($mobile)"
}

@Keep
@IgnoreExtraProperties
data class CommissionRequest(
    @DocumentId val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val category: String = "",
    val style: String = "",
    val size: String = "",
    val requirements: String = "",
    val referenceImageUrls: List<String> = emptyList(),
    val progressImageUrls: List<String> = emptyList(),
    val finalImageUrls: List<String> = emptyList(),
    val budgetInr: Long = 0L,
    val proposedPriceInr: Long = 0L,
    val shippingFeeInr: Long = 0L,
    val expectedDeliveryDate: String = "",
    val revisionPolicy: String = "Up to 2 minor revisions included before final dispatch.",
    val revisionsUsed: Long = 0L,
    val maxRevisions: Long = 2L,
    val status: String = OrderStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val orderType: String = OrderType.MARKETPLACE.name,
    val artworkId: String = "",
    val commissionRequestId: String = "",
    val title: String = "",
    val subtotalInr: Long = 0L,
    val shippingFeeInr: Long = 0L,
    val taxInr: Long = 0L,
    val discountInr: Long = 0L,
    val totalInr: Long = 0L,
    val platformCommissionRatePct: Long = 10L,
    val platformCommissionInr: Long = 0L,
    val artistShareInr: Long = 0L,
    val couponCode: String = "",
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val status: String = OrderStatus.PAYMENT_PENDING.name,
    val shippingAddressSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val clientId: String = "",
    val artistId: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val imageUrl: String = "",
    val readBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val clientId: String = "",
    val artistId: String = "",
    val amountInr: Long = 0L,
    val razorpayOrderId: String = "",
    val razorpayPaymentId: String = "",
    val status: String = PaymentStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artistId: String = "",
    val orderId: String = "",
    val type: String = TransactionType.PAYMENT.name,
    val amountInr: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShippingRecord(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val clientId: String = "",
    val artistId: String = "",
    val pickupAddress: String = "",
    val packageWeightKg: Double = 0.0,
    val packageDimensionsCm: String = "",
    val courierCompany: String = "",
    val trackingId: String = "",
    val trackingUrl: String = "",
    val dispatchDate: String = "",
    val receiptUrl: String = "",
    val providerMode: String = ShippingProviderMode.MANUAL_WORKFLOW.name,
    val status: String = ShippingStatus.SHIPPING_PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReviewRecord(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val artistId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val verifiedPurchase: Boolean = true,
    val visible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PayoutRecord(
    @DocumentId val id: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val amountInr: Long = 0L,
    val methodLabel: String = "UPI",
    val accountReference: String = "",
    val status: String = PayoutStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "",
    val referenceId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AbuseReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = ReportTargetType.ARTWORK.name,
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = ReportStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RefundRecord(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val clientId: String = "",
    val artistId: String = "",
    val amountInr: Long = 0L,
    val reason: String = "",
    val status: String = RefundStatus.REQUESTED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CouponRecord(
    @DocumentId val id: String = "",
    val code: String = "",
    val discountPct: Long = 0L,
    val maxDiscountInr: Long = 0L,
    val minSubtotalInr: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val platformCommissionPct: Long = 10L,
    val currencyCode: String = "INR",
    val taxPct: Long = 0L,
    val courierProviderConfigured: Boolean = false,
    val razorpayConfigured: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
