package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AbuseReport
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.CartItem
import com.example.data.model.ChatMessage
import com.example.data.model.CommissionRequest
import com.example.data.model.CouponRecord
import com.example.data.model.DeliveryAddress
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.PayoutRecord
import com.example.data.model.PayoutStatus
import com.example.data.model.RefundRecord
import com.example.data.model.RefundStatus
import com.example.data.model.ReportStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.ReviewRecord
import com.example.data.model.ShippingProviderMode
import com.example.data.model.ShippingRecord
import com.example.data.model.ShippingStatus
import com.example.data.model.TransactionRecord
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.util.CommissionCalculator
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OrdersRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logAndRethrow(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, operation, path)
            }
            throw error
        }

    // --- COMMISSIONS ---
    fun observeClientCommissions(clientId: String): Flow<List<CommissionRequest>> = flow {
        emitAll(
            db.collection("commission_requests")
                .whereEqualTo("clientId", clientId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommissionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(clientId, OperationType.LIST, "commission_requests")
        )
    }

    fun observeArtistCommissions(artistId: String): Flow<List<CommissionRequest>> = flow {
        emitAll(
            db.collection("commission_requests")
                .whereEqualTo("artistId", artistId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommissionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(artistId, OperationType.LIST, "commission_requests")
        )
    }

    suspend fun createCommissionRequest(
        clientName: String,
        artistId: String,
        artistName: String,
        category: String,
        style: String,
        size: String,
        requirements: String,
        budgetInr: Long,
        expectedDeliveryDate: String,
        revisionPolicy: String,
        referenceImageUrls: List<String>
    ): Result<String> {
        var path = "commission_requests"
        return try {
            val uid = requireUserId()
            require(requirements.trim().length >= 5) { "Please describe your artwork requirements (at least 5 characters)." }
            require(budgetInr >= 100L) { "Budget must be at least ₹100." }
            val ref = db.collection("commission_requests").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "clientId" to uid,
                "clientName" to clientName.trim().ifBlank { "Collector" }.take(80),
                "artistId" to artistId,
                "artistName" to artistName.trim().ifBlank { "Artist" }.take(80),
                "category" to category.trim().take(60),
                "style" to style.trim().take(80),
                "size" to size.trim().take(60),
                "requirements" to requirements.trim().take(2000),
                "budgetInr" to budgetInr,
                "expectedDeliveryDate" to expectedDeliveryDate.trim().ifBlank { "Flexible" }.take(40),
                "revisionPolicy" to revisionPolicy.trim().take(300),
                "revisionsUsed" to 0L,
                "maxRevisions" to 2L,
                "status" to OrderStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (referenceImageUrls.isNotEmpty()) {
                payload["referenceImageUrls"] = referenceImageUrls.filter { it.isNotBlank() }.take(6)
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun artistUpdateCommission(
        requestId: String,
        status: OrderStatus,
        proposedPriceInr: Long? = null,
        shippingFeeInr: Long? = null,
        expectedDeliveryDate: String? = null,
        progressImageUrls: List<String>? = null,
        finalImageUrls: List<String>? = null
    ): Result<Unit> {
        val path = "commission_requests/$requestId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (proposedPriceInr != null && proposedPriceInr >= 100L) updates["proposedPriceInr"] = proposedPriceInr
            if (shippingFeeInr != null && shippingFeeInr >= 0L) updates["shippingFeeInr"] = shippingFeeInr
            if (!expectedDeliveryDate.isNullOrBlank()) updates["expectedDeliveryDate"] = expectedDeliveryDate.trim().take(40)
            if (progressImageUrls != null) updates["progressImageUrls"] = progressImageUrls.filter { it.isNotBlank() }.take(12)
            if (finalImageUrls != null) updates["finalImageUrls"] = finalImageUrls.filter { it.isNotBlank() }.take(6)
            db.collection("commission_requests").document(requestId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clientUpdateCommission(requestId: String, status: OrderStatus, revisionsUsed: Long? = null): Result<Unit> {
        val path = "commission_requests/$requestId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (revisionsUsed != null) updates["revisionsUsed"] = revisionsUsed
            db.collection("commission_requests").document(requestId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS ---
    fun observeClientOrders(clientId: String): Flow<List<OrderRecord>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("clientId", clientId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(clientId, OperationType.LIST, "orders")
        )
    }

    fun observeArtistOrders(artistId: String): Flow<List<OrderRecord>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("artistId", artistId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(artistId, OperationType.LIST, "orders")
        )
    }

    /**
     * Creates an order in PAYMENT_PENDING status strictly.
     * Payment confirmation MUST occur through verified backend Razorpay Cloud Functions / webhooks.
     */
    suspend fun placeOrderFromCart(
        items: List<CartItem>,
        clientName: String,
        address: DeliveryAddress,
        coupon: CouponRecord? = null,
        taxPct: Long = 0L
    ): Result<List<String>> {
        var path = "orders"
        return try {
            val uid = requireUserId()
            require(items.isNotEmpty()) { "Your cart is empty." }
            val createdIds = mutableListOf<String>()
            val groupedByArtist = items.groupBy { it.artistId }
            val batch = db.batch()

            for ((artistId, artistItems) in groupedByArtist) {
                val subtotal = artistItems.sumOf { it.priceInr * it.quantity }
                val shipping = artistItems.sumOf { it.shippingFeeInr }
                val breakdown = CommissionCalculator.calculate(subtotal, shipping, taxPct, coupon)
                val orderRef = db.collection("orders").document()
                path = orderRef.path
                val orderTitle = if (artistItems.size == 1) artistItems.first().title else "${artistItems.first().title} + ${artistItems.size - 1} more"
                val orderPayload = mutableMapOf<String, Any>(
                    "clientId" to uid,
                    "clientName" to clientName.trim().ifBlank { "Collector" }.take(80),
                    "artistId" to artistId,
                    "artistName" to artistItems.first().artistName.take(80),
                    "orderType" to OrderType.MARKETPLACE.name,
                    "artworkId" to artistItems.first().artworkId,
                    "title" to orderTitle.take(140),
                    "subtotalInr" to breakdown.subtotalInr,
                    "shippingFeeInr" to breakdown.shippingFeeInr,
                    "taxInr" to breakdown.taxInr,
                    "discountInr" to breakdown.discountInr,
                    "totalInr" to breakdown.totalInr,
                    "platformCommissionRatePct" to breakdown.platformCommissionPct,
                    "platformCommissionInr" to breakdown.platformCommissionInr,
                    "artistShareInr" to breakdown.artistShareInr,
                    "paymentStatus" to PaymentStatus.PENDING.name,
                    "status" to OrderStatus.PAYMENT_PENDING.name,
                    "shippingAddressSummary" to address.formattedSummary().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (coupon != null && breakdown.discountInr > 0L) {
                    orderPayload["couponCode"] = coupon.code
                }
                batch.set(orderRef, orderPayload)
                createdIds.add(orderRef.id)

                for (item in artistItems) {
                    val itemRef = db.collection("order_items").document()
                    val itemPayload = mutableMapOf<String, Any>(
                        "orderId" to orderRef.id,
                        "clientId" to uid,
                        "artistId" to artistId,
                        "artworkId" to item.artworkId,
                        "title" to item.title.take(140),
                        "unitPriceInr" to item.priceInr,
                        "quantity" to item.quantity,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    if (item.imageUrl.isNotBlank()) itemPayload["imageUrl"] = item.imageUrl.take(600)
                    batch.set(itemRef, itemPayload)
                    batch.delete(db.collection("cart").document(item.id))
                }
            }
            batch.commit().await()
            Result.success(createdIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CHAT MESSAGES ---
    fun observeMessages(orderId: String, currentUserId: String): Flow<List<ChatMessage>> = flow {
        emitAll(
            db.collection("messages")
                .whereEqualTo("orderId", orderId)
                .whereArrayContains("memberUids", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(currentUserId, OperationType.LIST, "messages")
        )
    }

    suspend fun sendMessage(
        orderId: String,
        senderName: String,
        clientId: String,
        artistId: String,
        text: String,
        imageUrl: String = ""
    ): Result<Unit> {
        var path = "messages"
        return try {
            val uid = requireUserId()
            require(text.isNotBlank() || imageUrl.isNotBlank()) { "Message cannot be empty." }
            val ref = db.collection("messages").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "orderId" to orderId,
                "senderId" to uid,
                "senderName" to senderName.trim().ifBlank { "Member" }.take(80),
                "clientId" to clientId,
                "artistId" to artistId,
                "memberUids" to listOf(clientId, artistId),
                "text" to text.trim().take(2000),
                "readBy" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (imageUrl.isNotBlank()) payload["imageUrl"] = imageUrl.trim().take(600)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- SHIPPING ---
    fun observeShippingForArtist(artistId: String): Flow<List<ShippingRecord>> = flow {
        emitAll(
            db.collection("shipping")
                .whereEqualTo("artistId", artistId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShippingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(artistId, OperationType.LIST, "shipping")
        )
    }

    fun observeShippingForClient(clientId: String): Flow<List<ShippingRecord>> = flow {
        emitAll(
            db.collection("shipping")
                .whereEqualTo("clientId", clientId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShippingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(clientId, OperationType.LIST, "shipping")
        )
    }

    suspend fun upsertManualShipping(
        order: OrderRecord,
        pickupAddress: String,
        weightKg: Double,
        dimensionsCm: String,
        courierCompany: String,
        trackingId: String,
        trackingUrl: String,
        dispatchDate: String,
        status: ShippingStatus
    ): Result<Unit> {
        val docId = "ship_${order.id}".take(128)
        val path = "shipping/$docId"
        return try {
            val uid = requireUserId()
            check(uid == order.artistId) { "Only the assigned artist can manage shipping details." }
            val ref = db.collection("shipping").document(docId)
            val exists = ref.get().await().exists()
            val common = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (pickupAddress.isNotBlank()) common["pickupAddress"] = pickupAddress.trim().take(300)
            if (weightKg > 0.0) common["packageWeightKg"] = weightKg.coerceAtMost(200.0)
            if (dimensionsCm.isNotBlank()) common["packageDimensionsCm"] = dimensionsCm.trim().take(80)
            if (courierCompany.isNotBlank()) common["courierCompany"] = courierCompany.trim().take(80)
            if (trackingId.isNotBlank()) common["trackingId"] = trackingId.trim().take(100)
            if (trackingUrl.isNotBlank()) common["trackingUrl"] = trackingUrl.trim().take(400)
            if (dispatchDate.isNotBlank()) common["dispatchDate"] = dispatchDate.trim().take(40)

            if (!exists) {
                common["orderId"] = order.id
                common["clientId"] = order.clientId
                common["artistId"] = order.artistId
                common["providerMode"] = ShippingProviderMode.MANUAL_WORKFLOW.name
                common["createdAt"] = FieldValue.serverTimestamp()
                ref.set(common).await()
            } else {
                ref.update(common).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- REVIEWS ---
    fun observeVisibleReviews(currentUserId: String): Flow<List<ReviewRecord>> = flow {
        emitAll(
            db.collection("reviews")
                .whereEqualTo("visible", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReviewRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(currentUserId, OperationType.LIST, "reviews")
        )
    }

    suspend fun submitVerifiedReview(
        order: OrderRecord,
        rating: Long,
        comment: String
    ): Result<Unit> {
        val docId = "rev_${order.id}".take(128)
        val path = "reviews/$docId"
        return try {
            val uid = requireUserId()
            require(comment.trim().length >= 3) { "Please write at least 3 characters." }
            val payload = mapOf(
                "orderId" to order.id,
                "clientId" to uid,
                "clientName" to order.clientName.take(80),
                "artistId" to order.artistId,
                "rating" to rating.coerceIn(1L, 5L),
                "comment" to comment.trim().take(1000),
                "verifiedPurchase" to true,
                "visible" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("reviews").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- PAYOUTS ---
    fun observeArtistPayouts(artistId: String): Flow<List<PayoutRecord>> = flow {
        emitAll(
            db.collection("payouts")
                .whereEqualTo("artistId", artistId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PayoutRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(artistId, OperationType.LIST, "payouts")
        )
    }

    suspend fun requestPayout(
        artistName: String,
        amountInr: Long,
        methodLabel: String,
        accountReference: String
    ): Result<Unit> {
        var path = "payouts"
        return try {
            val uid = requireUserId()
            require(amountInr >= 100L) { "Minimum payout request is ₹100." }
            require(accountReference.trim().length >= 4) { "Enter valid UPI ID or bank account reference." }
            val ref = db.collection("payouts").document()
            path = ref.path
            val payload = mapOf(
                "artistId" to uid,
                "artistName" to artistName.trim().ifBlank { "Artist" }.take(80),
                "amountInr" to amountInr,
                "methodLabel" to methodLabel.trim().take(40),
                "accountReference" to accountReference.trim().take(100),
                "status" to PayoutStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- PAYMENTS & TRANSACTIONS (READ-ONLY FOR CLIENTS) ---
    fun observePaymentsForUser(uid: String, isArtist: Boolean): Flow<List<PaymentRecord>> = flow {
        val field = if (isArtist) "artistId" else "clientId"
        emitAll(
            db.collection("payments")
                .whereEqualTo(field, uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, OperationType.LIST, "payments")
        )
    }

    fun observeTransactionsForArtist(artistId: String): Flow<List<TransactionRecord>> = flow {
        emitAll(
            db.collection("transactions")
                .whereEqualTo("artistId", artistId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TransactionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(artistId, OperationType.LIST, "transactions")
        )
    }

    // --- NOTIFICATIONS ---
    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        emitAll(
            db.collection("notifications")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, "notifications")
        )
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> = try {
        requireUserId()
        db.collection("notifications").document(notificationId).update("read", true).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
        Result.failure(e)
    }

    // --- REPORTS & REFUNDS ---
    suspend fun submitReport(targetType: ReportTargetType, targetId: String, reason: String, details: String): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            require(reason.trim().length >= 3) { "Please provide a reason." }
            val ref = db.collection("reports").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "reporterId" to uid,
                "targetType" to targetType.name,
                "targetId" to targetId,
                "reason" to reason.trim().take(100),
                "status" to ReportStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (details.isNotBlank()) payload["details"] = details.trim().take(1000)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestRefund(order: OrderRecord, reason: String): Result<Unit> {
        var path = "refunds"
        return try {
            val uid = requireUserId()
            require(reason.trim().length >= 5) { "Please explain the refund reason (at least 5 characters)." }
            val ref = db.collection("refunds").document()
            path = ref.path
            val payload = mapOf(
                "orderId" to order.id,
                "clientId" to uid,
                "artistId" to order.artistId,
                "amountInr" to order.totalInr,
                "reason" to reason.trim().take(600),
                "status" to RefundStatus.REQUESTED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- COUPONS & SETTINGS ---
    fun observeActiveCoupons(currentUserId: String): Flow<List<CouponRecord>> = flow {
        emitAll(
            db.collection("coupons")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap -> snap.toObjects(CouponRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(currentUserId, OperationType.LIST, "coupons")
        )
    }

    fun observeAppSettings(currentUserId: String): Flow<AppSettings?> = flow {
        emitAll(
            db.collection("app_settings").document("platform")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(currentUserId, OperationType.GET, "app_settings/platform")
        )
    }

    // --- ADMIN OPERATIONS (Protected server-side by firestore.rules isAdmin()) ---
    suspend fun adminVerifyArtist(artistId: String, verified: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("artists").document(artistId).update(
            mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "artists/$artistId")
        Result.failure(e)
    }

    suspend fun adminToggleArtistSuspended(artistId: String, suspended: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("artists").document(artistId).update(
            mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "artists/$artistId")
        Result.failure(e)
    }

    suspend fun adminCreateCoupon(code: String, discountPct: Long, maxDiscountInr: Long, minSubtotalInr: Long): Result<Unit> = try {
        requireUserId()
        val normalized = code.trim().uppercase()
        require(Regex("^[A-Z0-9_\\-]{3,24}$").matches(normalized)) { "Coupon code must be 3-24 uppercase letters/digits." }
        val payload = mapOf(
            "code" to normalized,
            "discountPct" to discountPct.coerceIn(1L, 90L),
            "maxDiscountInr" to maxDiscountInr.coerceAtLeast(1L),
            "minSubtotalInr" to minSubtotalInr.coerceAtLeast(0L),
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("coupons").document(normalized).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "coupons/$code")
        Result.failure(e)
    }

    fun observeAllReportsForAdmin(adminUid: String): Flow<List<AbuseReport>> = flow {
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap -> snap.toObjects(AbuseReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(adminUid, OperationType.LIST, "reports")
        )
    }

    fun observeAllOrdersForAdmin(adminUid: String): Flow<List<OrderRecord>> = flow {
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap -> snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(adminUid, OperationType.LIST, "orders")
        )
    }

    fun observeAllPayoutsForAdmin(adminUid: String): Flow<List<PayoutRecord>> = flow {
        emitAll(
            db.collection("payouts")
                .snapshots()
                .map { snap -> snap.toObjects(PayoutRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(adminUid, OperationType.LIST, "payouts")
        )
    }

    suspend fun adminUpdatePayoutStatus(payoutId: String, status: PayoutStatus, adminNote: String): Result<Unit> = try {
        requireUserId()
        db.collection("payouts").document(payoutId).update(
            mapOf(
                "status" to status.name,
                "adminNote" to adminNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "payouts/$payoutId")
        Result.failure(e)
    }

    suspend fun adminUpdateReportStatus(reportId: String, status: ReportStatus): Result<Unit> = try {
        requireUserId()
        db.collection("reports").document(reportId).update(
            mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
        Result.failure(e)
    }
}
