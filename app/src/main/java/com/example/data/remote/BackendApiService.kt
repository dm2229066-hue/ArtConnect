package com.example.data.remote

import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Retrofit contract for the server-side Cloud Functions / backend API gateway.
 *
 * Security invariants:
 * - Razorpay KEY_SECRET and Shiprocket API passwords/tokens NEVER exist in the Android APK.
 * - Client calls backend HTTPS endpoints with Firebase ID token authorization.
 * - Order payment confirmation happens strictly after server-side signature verification & webhook.
 */
data class CreateRazorpayOrderRequest(
    val orderId: String
)

data class CreateRazorpayOrderResponse(
    val razorpayOrderId: String,
    val amountPaise: Long,
    val currency: String,
    val keyId: String
)

data class VerifyRazorpayPaymentRequest(
    val orderId: String,
    val razorpayOrderId: String,
    val razorpayPaymentId: String,
    val razorpaySignature: String
)

data class VerifyRazorpayPaymentResponse(
    val verified: Boolean,
    val paymentStatus: String,
    val message: String
)

data class ShiprocketBookingRequest(
    val orderId: String,
    val pickupAddress: String,
    val weightKg: Double,
    val lengthCm: Double,
    val breadthCm: Double,
    val heightCm: Double
)

data class ShiprocketBookingResponse(
    val booked: Boolean,
    val awbCode: String?,
    val courierName: String?,
    val trackingUrl: String?,
    val message: String
)

interface ArtConnectBackendApi {
    @POST("createRazorpayOrder")
    suspend fun createRazorpayOrder(
        @Body request: CreateRazorpayOrderRequest
    ): CreateRazorpayOrderResponse

    @POST("verifyRazorpayPayment")
    suspend fun verifyRazorpayPayment(
        @Body request: VerifyRazorpayPaymentRequest
    ): VerifyRazorpayPaymentResponse

    @POST("createShiprocketShipment")
    suspend fun createShiprocketShipment(
        @Body request: ShiprocketBookingRequest
    ): ShiprocketBookingResponse
}
