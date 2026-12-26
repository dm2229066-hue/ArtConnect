package com.example.data.util

import com.example.data.model.CouponRecord
import java.text.NumberFormat
import java.util.Locale

data class PriceBreakdown(
    val subtotalInr: Long,
    val discountInr: Long,
    val eligibleBaseInr: Long,
    val shippingFeeInr: Long,
    val taxInr: Long,
    val totalInr: Long,
    val platformCommissionPct: Long,
    val platformCommissionInr: Long,
    val artistShareInr: Long
)

object CommissionCalculator {
    const val PLATFORM_COMMISSION_PCT = 10L

    /**
     * Computes transparent 10% platform commission strictly on eligible artwork subtotal
     * (after coupon discount). Shipping charges and separately disclosed taxes are excluded.
     *
     * Note: Production orders MUST also recompute and verify these figures server-side
     * in Firebase Cloud Functions before creating Razorpay orders or releasing payouts.
     */
    fun calculate(
        subtotalInr: Long,
        shippingFeeInr: Long,
        taxPct: Long = 0L,
        coupon: CouponRecord? = null
    ): PriceBreakdown {
        val safeSubtotal = subtotalInr.coerceAtLeast(0L)
        val safeShipping = shippingFeeInr.coerceAtLeast(0L)
        val discountInr = if (coupon != null && coupon.active && safeSubtotal >= coupon.minSubtotalInr) {
            ((safeSubtotal * coupon.discountPct) / 100L).coerceAtMost(coupon.maxDiscountInr).coerceAtMost(safeSubtotal)
        } else {
            0L
        }
        val eligibleBase = (safeSubtotal - discountInr).coerceAtLeast(0L)
        val platformCommission = (eligibleBase * PLATFORM_COMMISSION_PCT) / 100L
        val artistShare = eligibleBase - platformCommission
        val taxInr = (eligibleBase * taxPct.coerceIn(0L, 28L)) / 100L
        val total = eligibleBase + safeShipping + taxInr

        return PriceBreakdown(
            subtotalInr = safeSubtotal,
            discountInr = discountInr,
            eligibleBaseInr = eligibleBase,
            shippingFeeInr = safeShipping,
            taxInr = taxInr,
            totalInr = total,
            platformCommissionPct = PLATFORM_COMMISSION_PCT,
            platformCommissionInr = platformCommission,
            artistShareInr = artistShare
        )
    }

    fun formatInr(amount: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        formatter.maximumFractionDigits = 0
        formatter.minimumFractionDigits = 0
        return formatter.format(amount)
    }

    fun isValidPinCode(pinCode: String): Boolean = Regex("^[0-9]{6}$").matches(pinCode.trim())

    fun isValidMobile(mobile: String): Boolean = Regex("^[0-9+\\-\\s]{10,15}$").matches(mobile.trim())
}
