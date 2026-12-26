package com.example

import com.example.data.model.CouponRecord
import com.example.data.util.CommissionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtConnectCommissionTest {

    @Test
    fun commission_for_1000_artwork_is_100_and_artist_share_is_900() {
        val result = CommissionCalculator.calculate(subtotalInr = 1000L, shippingFeeInr = 250L, taxPct = 0L)
        assertEquals(100L, result.platformCommissionInr)
        assertEquals(900L, result.artistShareInr)
        assertEquals(1250L, result.totalInr)
    }

    @Test
    fun commission_for_2000_artwork_excludes_shipping_and_tax() {
        val result = CommissionCalculator.calculate(subtotalInr = 2000L, shippingFeeInr = 450L, taxPct = 18L)
        assertEquals(200L, result.platformCommissionInr)
        assertEquals(1800L, result.artistShareInr)
        assertEquals(360L, result.taxInr)
        assertEquals(2810L, result.totalInr)
    }

    @Test
    fun coupon_reduces_eligible_commission_base_correctly() {
        val coupon = CouponRecord(code = "ART10", discountPct = 10L, maxDiscountInr = 500L, minSubtotalInr = 1000L, active = true)
        val result = CommissionCalculator.calculate(subtotalInr = 2000L, shippingFeeInr = 300L, taxPct = 0L, coupon = coupon)
        assertEquals(200L, result.discountInr)
        assertEquals(1800L, result.eligibleBaseInr)
        assertEquals(180L, result.platformCommissionInr)
        assertEquals(1620L, result.artistShareInr)
        assertEquals(2100L, result.totalInr)
    }

    @Test
    fun pin_code_validation_enforces_6_digits() {
        assertTrue(CommissionCalculator.isValidPinCode("400001"))
        assertFalse(CommissionCalculator.isValidPinCode("40001"))
        assertFalse(CommissionCalculator.isValidPinCode("40000A"))
    }
}
