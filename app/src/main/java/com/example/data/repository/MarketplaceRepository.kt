package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ArtistProfile
import com.example.data.model.Artwork
import com.example.data.model.ArtworkStatus
import com.example.data.model.CartItem
import com.example.data.model.CategoryItem
import com.example.data.model.ClientProfile
import com.example.data.model.DeliveryAddress
import com.example.data.model.PortfolioItem
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WishlistItem
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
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

class MarketplaceRepository(
    val db: FirebaseFirestore,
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

    // --- USER PROFILE ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    suspend fun createOrUpdateUserProfile(role: UserRole, displayName: String, email: String, photoUrl: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val cleanName = displayName.trim().ifBlank { "ArtConnect User" }.take(80)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to email.take(160),
                    "photoUrl" to photoUrl.take(600),
                    "role" to role.name,
                    "suspended" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null && it != "" || it is Boolean }
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "role" to role.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClientProfile(fullName: String, phone: String, city: String): Result<Unit> {
        var path = "clients/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            path = "clients/$uid"
            val ref = db.collection("clients").document(uid)
            val exists = ref.get().await().exists()
            val nameClean = fullName.trim().ifBlank { "Collector" }.take(80)
            if (!exists) {
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to nameClean,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).toMutableMap().apply {
                    if (phone.isNotBlank()) put("phone", phone.trim().take(20))
                    if (city.isNotBlank()) put("city", city.trim().take(80))
                }
                ref.set(payload).await()
            } else {
                val updates = mapOf<String, Any>(
                    "fullName" to nameClean,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).toMutableMap().apply {
                    if (phone.isNotBlank()) put("phone", phone.trim().take(20))
                    if (city.isNotBlank()) put("city", city.trim().take(80))
                }
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeClientProfile(userId: String): Flow<ClientProfile?> = flow {
        val path = "clients/$userId"
        emitAll(
            db.collection("clients").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(ClientProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    // --- ARTISTS ---
    fun observeArtists(currentUserId: String): Flow<List<ArtistProfile>> = flow {
        val path = "artists"
        emitAll(
            db.collection("artists")
                .whereEqualTo("suspended", false)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ArtistProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.ratingAvg }
                }
                .logAndRethrow(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeMyArtistProfile(artistId: String): Flow<ArtistProfile?> = flow {
        val path = "artists/$artistId"
        emitAll(
            db.collection("artists").document(artistId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(ArtistProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(artistId, OperationType.GET, path)
        )
    }

    suspend fun saveArtistProfile(
        studioName: String,
        bio: String,
        location: String,
        categories: List<String>,
        availableForCommission: Boolean,
        photoUrl: String = "",
        coverUrl: String = ""
    ): Result<Unit> {
        var path = "artists/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(studioName.trim().length >= 2) { "Studio name must be at least 2 characters." }
            require(location.trim().length >= 2) { "Location must be at least 2 characters." }
            path = "artists/$uid"
            val ref = db.collection("artists").document(uid)
            val snap = ref.get().await()
            val cleanCats = categories.filter { it.isNotBlank() }.take(12)
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "studioName" to studioName.trim().take(80),
                    "bio" to bio.trim().take(800),
                    "location" to location.trim().take(100),
                    "categories" to cleanCats,
                    "availableForCommission" to availableForCommission,
                    "verified" to false,
                    "suspended" to false,
                    "ratingAvg" to 0.0,
                    "reviewCount" to 0L,
                    "completedOrdersCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photoUrl.isNotBlank()) payload["photoUrl"] = photoUrl.take(600)
                if (coverUrl.isNotBlank()) payload["coverUrl"] = coverUrl.take(600)
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "studioName" to studioName.trim().take(80),
                    "bio" to bio.trim().take(800),
                    "location" to location.trim().take(100),
                    "categories" to cleanCats,
                    "availableForCommission" to availableForCommission,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photoUrl.isNotBlank()) updates["photoUrl"] = photoUrl.take(600)
                if (coverUrl.isNotBlank()) updates["coverUrl"] = coverUrl.take(600)
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ARTWORKS ---
    fun observeAvailableArtworks(currentUserId: String): Flow<List<Artwork>> = flow {
        val path = "artworks"
        emitAll(
            db.collection("artworks")
                .whereEqualTo("status", ArtworkStatus.AVAILABLE.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Artwork::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeArtistArtworks(artistId: String): Flow<List<Artwork>> = flow {
        val path = "artworks"
        emitAll(
            db.collection("artworks")
                .whereEqualTo("artistId", artistId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Artwork::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(artistId, OperationType.LIST, path)
        )
    }

    suspend fun createArtwork(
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
        imageUrls: List<String>
    ): Result<Unit> {
        var path = "artworks"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Title must be at least 2 characters." }
            require(priceInr >= 100L) { "Price must be at least ₹100." }
            require(stock >= 0L) { "Stock cannot be negative." }
            val docRef = db.collection("artworks").document()
            path = docRef.path
            val status = if (stock > 0L) ArtworkStatus.AVAILABLE.name else ArtworkStatus.OUT_OF_STOCK.name
            val payload = mutableMapOf<String, Any>(
                "artistId" to uid,
                "artistName" to artistName.trim().ifBlank { "Artist Studio" }.take(80),
                "title" to title.trim().take(120),
                "description" to description.trim().take(2000),
                "category" to category.trim().ifBlank { "Custom Artwork" }.take(60),
                "medium" to medium.trim().ifBlank { "Mixed Media" }.take(120),
                "dimensions" to dimensions.trim().ifBlank { "12 x 16 in" }.take(80),
                "priceInr" to priceInr,
                "shippingFeeInr" to shippingFeeInr.coerceAtLeast(0L),
                "stock" to stock,
                "status" to status,
                "processingDays" to processingDays.coerceIn(1L, 180L),
                "imageUrls" to imageUrls.filter { it.isNotBlank() }.take(8),
                "featured" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (artistLocation.isNotBlank()) payload["artistLocation"] = artistLocation.trim().take(100)
            if (shippingInfo.isNotBlank()) payload["shippingInfo"] = shippingInfo.trim().take(500)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateArtworkStockAndStatus(artworkId: String, stock: Long, status: ArtworkStatus): Result<Unit> {
        val path = "artworks/$artworkId"
        return try {
            requireUserId()
            db.collection("artworks").document(artworkId).update(
                mapOf(
                    "stock" to stock.coerceAtLeast(0L),
                    "status" to status.name,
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

    // --- CATEGORIES ---
    fun observeCategories(currentUserId: String): Flow<List<CategoryItem>> = flow {
        val path = "categories"
        emitAll(
            db.collection("categories")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .logAndRethrow(currentUserId, OperationType.LIST, path)
        )
    }

    // --- PORTFOLIOS ---
    fun observePortfolio(artistId: String): Flow<List<PortfolioItem>> = flow {
        val path = "portfolios"
        emitAll(
            db.collection("portfolios")
                .whereEqualTo("artistId", artistId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PortfolioItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(artistId, OperationType.LIST, path)
        )
    }

    suspend fun addPortfolioItem(title: String, category: String, imageUrl: String, notes: String): Result<Unit> {
        var path = "portfolios"
        return try {
            val uid = requireUserId()
            require(title.trim().isNotEmpty()) { "Title is required." }
            val ref = db.collection("portfolios").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "artistId" to uid,
                "title" to title.trim().take(100),
                "category" to category.trim().ifBlank { "Custom Artwork" }.take(60),
                "imageUrl" to imageUrl.trim().take(600),
                "visible" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (notes.isNotBlank()) payload["notes"] = notes.trim().take(500)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- WISHLIST ---
    fun observeWishlist(userId: String): Flow<List<WishlistItem>> = flow {
        val path = "wishlist"
        emitAll(
            db.collection("wishlist")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun toggleWishlist(artwork: Artwork, existingId: String?): Result<Unit> {
        var path = "wishlist"
        return try {
            val uid = requireUserId()
            if (existingId != null && existingId.isNotBlank()) {
                path = "wishlist/$existingId"
                db.collection("wishlist").document(existingId).delete().await()
            } else {
                val docId = "${uid}_${artwork.id}".take(128)
                path = "wishlist/$docId"
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "artworkId" to artwork.id,
                    "title" to artwork.title.take(120),
                    "artistName" to artwork.artistName.take(80),
                    "priceInr" to artwork.priceInr,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                artwork.imageUrls.firstOrNull()?.takeIf { it.isNotBlank() }?.let {
                    payload["imageUrl"] = it.take(600)
                }
                db.collection("wishlist").document(docId).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- CART ---
    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val path = "cart"
        emitAll(
            db.collection("cart")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun addToCart(artwork: Artwork): Result<Unit> {
        var path = "cart"
        return try {
            val uid = requireUserId()
            require(artwork.stock > 0L && artwork.status == ArtworkStatus.AVAILABLE.name) {
                "This original artwork is no longer available."
            }
            val docId = "${uid}_${artwork.id}".take(128)
            path = "cart/$docId"
            val ref = db.collection("cart").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val currentQty = (snap.getLong("quantity") ?: 1L)
                if (currentQty >= artwork.stock) {
                    return Result.failure(IllegalStateException("Maximum available stock (${artwork.stock}) already in cart."))
                }
                ref.update("quantity", currentQty + 1L).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "artworkId" to artwork.id,
                    "artistId" to artwork.artistId,
                    "artistName" to artwork.artistName.take(80),
                    "title" to artwork.title.take(120),
                    "priceInr" to artwork.priceInr,
                    "shippingFeeInr" to artwork.shippingFeeInr,
                    "quantity" to 1L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                artwork.imageUrls.firstOrNull()?.takeIf { it.isNotBlank() }?.let {
                    payload["imageUrl"] = it.take(600)
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(cartItemId: String, quantity: Long): Result<Unit> {
        val path = "cart/$cartItemId"
        return try {
            requireUserId()
            if (quantity <= 0L) {
                db.collection("cart").document(cartItemId).delete().await()
            } else {
                db.collection("cart").document(cartItemId).update("quantity", quantity.coerceAtMost(20L)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(cartItemId: String): Result<Unit> {
        val path = "cart/$cartItemId"
        return try {
            requireUserId()
            db.collection("cart").document(cartItemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ADDRESSES ---
    fun observeAddresses(userId: String): Flow<List<DeliveryAddress>> = flow {
        val path = "addresses"
        emitAll(
            db.collection("addresses")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DeliveryAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.defaultAddress }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveAddress(address: DeliveryAddress): Result<Unit> {
        var path = "addresses"
        return try {
            val uid = requireUserId()
            require(address.fullName.trim().length >= 2) { "Full name is required." }
            require(Regex("^[0-9]{6}$").matches(address.pinCode.trim())) { "Enter a valid 6-digit Indian PIN code." }
            require(address.mobile.trim().length in 10..15) { "Enter a valid mobile number." }
            val ref = db.collection("addresses").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "fullName" to address.fullName.trim().take(80),
                "mobile" to address.mobile.trim().take(15),
                "houseNumber" to address.houseNumber.trim().take(60),
                "streetArea" to address.streetArea.trim().take(160),
                "city" to address.city.trim().take(80),
                "state" to address.state.trim().take(80),
                "pinCode" to address.pinCode.trim(),
                "defaultAddress" to address.defaultAddress,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (address.instructions.isNotBlank()) payload["instructions"] = address.instructions.trim().take(300)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> {
        val path = "addresses/$addressId"
        return try {
            requireUserId()
            db.collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
