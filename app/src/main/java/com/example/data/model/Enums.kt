package com.example.data.model

enum class UserRole(val label: String) {
    CLIENT("Collector / Client"),
    ARTIST("Fine Artist")
}

enum class ArtworkStatus(val label: String) {
    AVAILABLE("Available"),
    SOLD("Sold"),
    OUT_OF_STOCK("Out of Stock"),
    HIDDEN("Hidden")
}

enum class OrderType(val label: String) {
    MARKETPLACE("Original Artwork"),
    COMMISSION("Custom Commission")
}

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    PAYMENT_PENDING("Payment Pending"),
    IN_PROGRESS("In Progress"),
    ARTWORK_SUBMITTED("Artwork Submitted"),
    REVISION_REQUESTED("Revision Requested"),
    APPROVED("Approved"),
    SHIPPING("Shipping"),
    DELIVERED("Delivered"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    DISPUTED("Disputed")
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending Verification"),
    VERIFIED("Verified"),
    FAILED("Failed"),
    REFUNDED("Refunded")
}

enum class ShippingStatus(val label: String) {
    SHIPPING_PENDING("Shipping Pending"),
    READY_FOR_PICKUP("Ready for Pickup"),
    DISPATCHED("Dispatched"),
    IN_TRANSIT("In Transit"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    DELIVERY_FAILED("Delivery Failed"),
    RETURNED("Returned")
}

enum class ShippingProviderMode(val label: String) {
    MANUAL_WORKFLOW("Manual Courier Workflow"),
    SHIPROCKET_API("Shiprocket API")
}

enum class PayoutStatus(val label: String) {
    PENDING("Pending Review"),
    APPROVED("Approved"),
    COMPLETED("Completed"),
    REJECTED("Rejected")
}

enum class ReportTargetType(val label: String) {
    USER("User"),
    ARTIST("Artist"),
    ARTWORK("Artwork"),
    REVIEW("Review"),
    ORDER("Order")
}

enum class ReportStatus(val label: String) {
    OPEN("Open"),
    REVIEWED("Reviewed"),
    RESOLVED("Resolved"),
    DISMISSED("Dismissed")
}

enum class RefundStatus(val label: String) {
    REQUESTED("Requested"),
    APPROVED("Approved"),
    PROCESSED("Processed"),
    REJECTED("Rejected")
}

enum class TransactionType(val label: String) {
    PAYMENT("Payment"),
    COMMISSION("Platform Commission (10%)"),
    ARTIST_CREDIT("Artist Earnings"),
    REFUND("Refund"),
    PAYOUT("Payout")
}

val ART_CATEGORIES = listOf(
    "Pencil Sketch",
    "Realistic Portrait",
    "Canvas Painting",
    "Watercolor",
    "Oil Painting",
    "Acrylic Painting",
    "Digital Illustration",
    "Anime Art",
    "Landscape",
    "Abstract Art",
    "Custom Artwork"
)

val PACKAGING_RECOMMENDATIONS = listOf(
    "Acid-free protective glassine/butter paper wrapping over artwork surface",
    "Multi-layer bubble wrap cushioning on front and back",
    "Heavy-duty double-wall corrugated cardboard outer box",
    "Rigid corner protectors for stretched canvas frames",
    "Moisture-barrier poly sleeve seal inside parcel",
    "Clear 'FRAGILE — DO NOT BEND' handling label on both sides"
)

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
