package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AccountStatus
import com.example.data.model.ActivityLog
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.AppNotification
import com.example.data.model.BOOTSTRAPPED_OWNER_EMAIL
import com.example.data.model.Category
import com.example.data.model.Enquiry
import com.example.data.model.EnquiryChannel
import com.example.data.model.EnquiryStatus
import com.example.data.model.Product
import com.example.data.model.ProductAvailability
import com.example.data.model.STORE_ID
import com.example.data.model.StaffPermission
import com.example.data.model.StoreSettings
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WishlistItem
import com.example.util.ImageUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class StoreRepository(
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

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operationType: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operationType, path)
            }
            throw error
        }

    // --- Profile & Bootstrapping ---

    suspend fun ensureUserProfile(firebaseUser: FirebaseUser): Result<UserProfile> {
        val uid = firebaseUser.uid
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val email = (firebaseUser.email ?: "user@panelstore.app").take(120)
            val displayName = (firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@")
                ?: "Panel Store User").take(60)
            val photoUrl = firebaseUser.photoUrl?.toString()?.take(500)
            val isVerified = firebaseUser.isEmailVerified

            if (!snap.exists()) {
                val isBootstrapOwner = isVerified && email.equals(BOOTSTRAPPED_OWNER_EMAIL, ignoreCase = false)
                val initialRole = if (isBootstrapOwner) UserRole.OWNER else UserRole.CUSTOMER
                val initialPerms = if (isBootstrapOwner) StaffPermission.entries.map { it.name } else emptyList()

                val payload = mapOf(
                    "uid" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "photoUrl" to photoUrl,
                    "role" to initialRole.name,
                    "permissions" to initialPerms,
                    "accountStatus" to AccountStatus.ACTIVE.name,
                    "emailVerified" to isVerified,
                    "notifyAnnouncements" to true,
                    "notifyEnquiries" to true,
                    "notifyProducts" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                docRef.set(payload).await()
                val created = docRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(
                        id = uid,
                        uid = uid,
                        email = email,
                        displayName = displayName,
                        photoUrl = photoUrl,
                        role = initialRole.name,
                        permissions = initialPerms,
                        accountStatus = AccountStatus.ACTIVE.name,
                        emailVerified = isVerified
                    )
                if (isBootstrapOwner) {
                    seedStarterCatalogIfEmpty(created)
                }
                pushNotification(
                    uid,
                    "Welcome to Panel Store",
                    "Your verified account is active. Browse digital panels or reach out to sellers anytime.",
                    "ACCOUNT"
                )
                Result.success(created)
            } else {
                val updates = mutableMapOf<String, Any>(
                    "email" to email,
                    "displayName" to displayName,
                    "emailVerified" to isVerified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photoUrl != null) {
                    updates["photoUrl"] = photoUrl
                }
                docRef.update(updates).await()
                val profile = docRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, uid = uid, email = email, displayName = displayName)
                if (profile.parsedRole == UserRole.OWNER) {
                    seedStarterCatalogIfEmpty(profile)
                }
                Result.success(profile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(
        uid: String,
        displayName: String,
        sellerDiscord: String?,
        sellerInstagram: String?,
        notifyAnnouncements: Boolean,
        notifyEnquiries: Boolean,
        notifyProducts: Boolean
    ): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Cannot update another user's profile." }
            val trimmed = displayName.trim()
            require(trimmed.length in 1..60) { "Display name must be 1 to 60 characters." }

            val updates = mutableMapOf<String, Any>(
                "displayName" to trimmed,
                "notifyAnnouncements" to notifyAnnouncements,
                "notifyEnquiries" to notifyEnquiries,
                "notifyProducts" to notifyProducts,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!sellerDiscord.isNullOrBlank()) {
                updates["sellerDiscord"] = sellerDiscord.trim().take(300)
            }
            if (!sellerInstagram.isNullOrBlank()) {
                updates["sellerInstagram"] = sellerInstagram.trim().take(300)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Real-Time Streams ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid) { "User mismatch while observing profile" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(currentUid, OperationType.GET, path)
        )
    }

    fun observeStoreSettings(): Flow<StoreSettings> = flow {
        val uid = requireUserId()
        val path = "store_settings/global"
        emitAll(
            db.collection("store_settings").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(StoreSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: StoreSettings()
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeCategories(): Flow<List<Category>> = flow {
        val uid = requireUserId()
        val path = "categories"
        emitAll(
            db.collection("categories")
                .whereEqualTo("storeId", STORE_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection("products")
                .whereEqualTo("storeId", STORE_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Product> { it.featured }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeWishlist(uid: String): Flow<List<WishlistItem>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid) { "User mismatch while observing wishlist" }
        val path = "users/$uid/wishlist"
        emitAll(
            db.collection("users").document(uid).collection("wishlist")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(currentUid, OperationType.LIST, path)
        )
    }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid) { "User mismatch while observing notifications" }
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(currentUid, OperationType.LIST, path)
        )
    }

    fun observeAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .whereEqualTo("storeId", STORE_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Announcement> { it.pinned }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyEnquiries(uid: String): Flow<List<Enquiry>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid) { "User mismatch while observing enquiries" }
        val path = "enquiries"
        emitAll(
            db.collection("enquiries")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Enquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(currentUid, OperationType.LIST, path)
        )
    }

    fun observeSellerEnquiries(uid: String): Flow<List<Enquiry>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid) { "User mismatch while observing seller enquiries" }
        val path = "enquiries"
        emitAll(
            db.collection("enquiries")
                .whereEqualTo("assignedSellerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Enquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(currentUid, OperationType.LIST, path)
        )
    }

    fun observeAllEnquiries(): Flow<List<Enquiry>> = flow {
        val uid = requireUserId()
        val path = "enquiries"
        emitAll(
            db.collection("enquiries")
                .whereEqualTo("storeId", STORE_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Enquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.parsedRole.level }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeActivityLogs(): Flow<List<ActivityLog>> = flow {
        val uid = requireUserId()
        val path = "activity_logs"
        emitAll(
            db.collection("activity_logs")
                .whereEqualTo("storeId", STORE_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Customer Actions ---

    suspend fun toggleWishlist(uid: String, product: Product, isCurrentlyWishlisted: Boolean): Result<Boolean> {
        val docPath = "users/$uid/wishlist/${product.id}"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "User mismatch" }
            require(product.id.isNotBlank()) { "Product ID required" }
            val docRef = db.collection("users").document(uid).collection("wishlist").document(product.id)
            if (isCurrentlyWishlisted) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "productId" to product.id,
                    "productName" to product.name.take(80),
                    "price" to product.price,
                    "currency" to product.currency.ifBlank { "INR" }.take(8),
                    "imageData" to product.imageData?.takeIf { it.isNotBlank() && it.length <= 250000 },
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(uid: String, notifId: String): Result<Unit> {
        val docPath = "users/$uid/notifications/$notifId"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "User mismatch" }
            db.document(docPath).update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearNotification(uid: String, notifId: String): Result<Unit> {
        val docPath = "users/$uid/notifications/$notifId"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "User mismatch" }
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementProductView(productId: String): Result<Unit> {
        val docPath = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID required" }
            db.collection("products").document(productId).update(
                mapOf(
                    "viewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createEnquiry(
        user: UserProfile,
        product: Product?,
        subject: String,
        message: String,
        channel: EnquiryChannel
    ): Result<String> {
        val colPath = "enquiries"
        return try {
            val uid = requireUserId()
            require(uid == user.uid) { "Authenticated user mismatch" }
            val trimmedSubject = subject.trim()
            val trimmedMessage = message.trim()
            require(trimmedSubject.length in 2..100) { "Subject must be 2-100 characters" }
            require(trimmedMessage.length in 2..1500) { "Message must be 2-1500 characters" }

            val docRef = db.collection(colPath).document()
            val payload = mapOf(
                "storeId" to STORE_ID,
                "userId" to uid,
                "userEmail" to user.email.take(120),
                "userName" to user.displayName.ifBlank { "Customer" }.take(60),
                "productId" to product?.id?.takeIf { it.isNotBlank() },
                "productName" to product?.name?.takeIf { it.isNotBlank() }?.take(80),
                "assignedSellerUid" to product?.assignedSellerUid?.takeIf { it.isNotBlank() },
                "subject" to trimmedSubject,
                "message" to trimmedMessage,
                "channel" to channel.name,
                "status" to EnquiryStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            if (product != null && product.id.isNotBlank()) {
                runCatching {
                    db.collection("products").document(product.id).update(
                        mapOf(
                            "enquiryCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun closeOwnEnquiry(enquiryId: String): Result<Unit> {
        val docPath = "enquiries/$enquiryId"
        return try {
            requireUserId()
            require(enquiryId.isNotBlank()) { "Enquiry ID required" }
            db.collection("enquiries").document(enquiryId).update(
                mapOf(
                    "status" to EnquiryStatus.CLOSED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin, Staff & Seller Mutations ---

    suspend fun saveProduct(
        actor: UserProfile,
        existingId: String?,
        name: String,
        shortDescription: String,
        category: Category,
        price: Double,
        currency: String,
        description: String,
        features: List<String>,
        specifications: List<String>,
        imageData: String?,
        galleryImages: List<String>,
        availability: ProductAvailability,
        featured: Boolean,
        assignedSellerUid: String?,
        assignedSellerName: String?,
        sellerDiscordLink: String?,
        sellerInstagramLink: String?
    ): Result<Unit> {
        val trimmedName = name.trim()
        val trimmedShort = shortDescription.trim().take(180)
        val trimmedDesc = description.trim()
        val cleanFeatures = features.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
        val cleanSpecs = specifications.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
        val cleanCurrency = currency.trim().uppercase().ifBlank { "INR" }.take(8)
        val cleanImage = imageData?.trim()?.takeIf { it.isNotBlank() }
        val cleanGallery = galleryImages.map { it.trim() }.filter { it.isNotEmpty() }.take(5)

        val targetId = existingId?.takeIf { it.isNotBlank() }
        val docRef = if (targetId != null) {
            db.collection("products").document(targetId)
        } else {
            db.collection("products").document()
        }
        return try {
            val uid = requireUserId()
            require(trimmedName.length in 2..80) { "Product name must be 2-80 characters" }
            require(trimmedDesc.length in 1..2000) { "Description must be 1-2000 characters" }
            require(price in 0.0..10_000_000.0) { "Price must be between 0 and 10,000,000" }
            require(category.id.isNotBlank()) { "Please select a valid category" }

            if (targetId == null) {
                val payload = mapOf(
                    "storeId" to STORE_ID,
                    "name" to trimmedName,
                    "shortDescription" to trimmedShort,
                    "categoryId" to category.id,
                    "categoryName" to category.name.take(40),
                    "price" to price,
                    "currency" to cleanCurrency,
                    "description" to trimmedDesc,
                    "features" to cleanFeatures,
                    "specifications" to cleanSpecs,
                    "imageData" to cleanImage,
                    "galleryImages" to cleanGallery,
                    "availability" to availability.name,
                    "featured" to featured,
                    "viewCount" to 0L,
                    "enquiryCount" to 0L,
                    "assignedSellerUid" to assignedSellerUid?.takeIf { it.isNotBlank() },
                    "assignedSellerName" to assignedSellerName?.takeIf { it.isNotBlank() }?.take(60),
                    "sellerDiscordLink" to sellerDiscordLink?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                    "sellerInstagramLink" to sellerInstagramLink?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                logActivity(actor, "PRODUCT_CREATED", "PRODUCT", docRef.id, "Created panel '$trimmedName' ($cleanCurrency $price)")
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to trimmedName,
                    "shortDescription" to trimmedShort,
                    "categoryId" to category.id,
                    "categoryName" to category.name.take(40),
                    "price" to price,
                    "currency" to cleanCurrency,
                    "description" to trimmedDesc,
                    "features" to cleanFeatures,
                    "specifications" to cleanSpecs,
                    "galleryImages" to cleanGallery,
                    "availability" to availability.name,
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanImage != null) {
                    updates["imageData"] = cleanImage
                }
                if (!assignedSellerUid.isNullOrBlank()) {
                    updates["assignedSellerUid"] = assignedSellerUid
                    updates["assignedSellerName"] = (assignedSellerName ?: "Seller").take(60)
                }
                if (!sellerDiscordLink.isNullOrBlank()) {
                    updates["sellerDiscordLink"] = sellerDiscordLink.trim().take(300)
                }
                if (!sellerInstagramLink.isNullOrBlank()) {
                    updates["sellerInstagramLink"] = sellerInstagramLink.trim().take(300)
                }
                docRef.update(updates).await()
                logActivity(actor, "PRODUCT_UPDATED", "PRODUCT", docRef.id, "Updated panel '$trimmedName' (${availability.displayName})")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (targetId == null) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(actor: UserProfile, product: Product): Result<Unit> {
        val docPath = "products/${product.id}"
        return try {
            requireUserId()
            require(product.id.isNotBlank()) { "Product ID required" }
            db.document(docPath).delete().await()
            logActivity(actor, "PRODUCT_DELETED", "PRODUCT", product.id, "Deleted panel '${product.name}'")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(
        actor: UserProfile,
        existingId: String?,
        name: String,
        description: String,
        iconName: String,
        sortOrder: Long
    ): Result<Unit> {
        val trimmedName = name.trim()
        val trimmedDesc = description.trim()
        val targetId = existingId?.takeIf { it.isNotBlank() }
        val docRef = if (targetId != null) {
            db.collection("categories").document(targetId)
        } else {
            db.collection("categories").document()
        }
        return try {
            requireUserId()
            require(trimmedName.length in 2..40) { "Category name must be 2-40 characters" }
            require(trimmedDesc.length <= 200) { "Description must be <= 200 characters" }
            require(sortOrder in 0L..1000L) { "Sort order must be 0-1000" }

            if (targetId == null) {
                val payload = mapOf(
                    "storeId" to STORE_ID,
                    "name" to trimmedName,
                    "description" to trimmedDesc,
                    "iconName" to iconName.ifBlank { "GridView" }.take(40),
                    "sortOrder" to sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                logActivity(actor, "CATEGORY_CREATED", "CATEGORY", docRef.id, "Added category '$trimmedName'")
            } else {
                docRef.update(
                    mapOf(
                        "name" to trimmedName,
                        "description" to trimmedDesc,
                        "iconName" to iconName.ifBlank { "GridView" }.take(40),
                        "sortOrder" to sortOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logActivity(actor, "CATEGORY_UPDATED", "CATEGORY", docRef.id, "Updated category '$trimmedName'")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (targetId == null) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(actor: UserProfile, category: Category): Result<Unit> {
        val docPath = "categories/${category.id}"
        return try {
            requireUserId()
            require(category.id.isNotBlank()) { "Category ID required" }
            db.document(docPath).delete().await()
            logActivity(actor, "CATEGORY_DELETED", "CATEGORY", category.id, "Removed category '${category.name}'")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAnnouncement(
        actor: UserProfile,
        existingId: String?,
        title: String,
        message: String,
        priority: AnnouncementPriority,
        pinned: Boolean
    ): Result<Unit> {
        val trimmedTitle = title.trim()
        val trimmedMsg = message.trim()
        val targetId = existingId?.takeIf { it.isNotBlank() }
        val docRef = if (targetId != null) {
            db.collection("announcements").document(targetId)
        } else {
            db.collection("announcements").document()
        }
        return try {
            val uid = requireUserId()
            require(trimmedTitle.length in 2..100) { "Title must be 2-100 characters" }
            require(trimmedMsg.length in 2..1000) { "Message must be 2-1000 characters" }

            if (targetId == null) {
                val payload = mapOf(
                    "storeId" to STORE_ID,
                    "title" to trimmedTitle,
                    "message" to trimmedMsg,
                    "priority" to priority.name,
                    "pinned" to pinned,
                    "authorUid" to uid,
                    "authorName" to actor.displayName.ifBlank { "Staff" }.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                logActivity(actor, "ANNOUNCEMENT_POSTED", "ANNOUNCEMENT", docRef.id, "Published '$trimmedTitle'")
            } else {
                docRef.update(
                    mapOf(
                        "title" to trimmedTitle,
                        "message" to trimmedMsg,
                        "priority" to priority.name,
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logActivity(actor, "ANNOUNCEMENT_UPDATED", "ANNOUNCEMENT", docRef.id, "Updated '$trimmedTitle'")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (targetId == null) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(actor: UserProfile, announcement: Announcement): Result<Unit> {
        val docPath = "announcements/${announcement.id}"
        return try {
            requireUserId()
            require(announcement.id.isNotBlank()) { "Announcement ID required" }
            db.document(docPath).delete().await()
            logActivity(actor, "ANNOUNCEMENT_DELETED", "ANNOUNCEMENT", announcement.id, "Deleted '${announcement.title}'")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun replyToEnquiry(
        actor: UserProfile,
        enquiry: Enquiry,
        newStatus: EnquiryStatus,
        staffReply: String,
        internalNote: String? = null
    ): Result<Unit> {
        val docPath = "enquiries/${enquiry.id}"
        return try {
            val uid = requireUserId()
            require(enquiry.id.isNotBlank()) { "Enquiry ID required" }
            val trimmedReply = staffReply.trim()
            val trimmedNote = internalNote?.trim()
            require(trimmedReply.length <= 1500) { "Reply must be <= 1500 characters" }

            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "repliedByUid" to uid,
                "repliedByName" to actor.displayName.ifBlank { actor.parsedRole.displayName }.take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (trimmedReply.isNotEmpty()) {
                updates["staffReply"] = trimmedReply
            }
            if (!trimmedNote.isNullOrEmpty()) {
                updates["internalNote"] = trimmedNote.take(1000)
            }
            db.document(docPath).update(updates).await()

            if (trimmedReply.isNotEmpty()) {
                pushNotification(
                    enquiry.userId,
                    "Support Reply: ${enquiry.subject}",
                    trimmedReply.take(200),
                    "ENQUIRY",
                    enquiry.id
                )
            }

            logActivity(
                actor,
                "ENQUIRY_UPDATED",
                "ENQUIRY",
                enquiry.id,
                "Set enquiry '${enquiry.subject}' to ${newStatus.displayName}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleAndPermissions(
        actor: UserProfile,
        targetUser: UserProfile,
        newRole: UserRole,
        newPermissions: Set<StaffPermission>,
        newStatus: AccountStatus
    ): Result<Unit> {
        val docPath = "users/${targetUser.uid}"
        return try {
            requireUserId()
            require(targetUser.uid.isNotBlank()) { "Target user ID required" }
            val permNames = newPermissions.take(20).map { it.name }
            db.document(docPath).update(
                mapOf(
                    "role" to newRole.name,
                    "permissions" to permNames,
                    "accountStatus" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            pushNotification(
                targetUser.uid,
                "Account Role Updated",
                "Your role is now ${newRole.displayName} (${newStatus.displayName}).",
                "ACCOUNT"
            )
            logActivity(
                actor,
                "USER_ROLE_UPDATED",
                "USER",
                targetUser.uid,
                "Updated ${targetUser.displayName}: role=${newRole.displayName}, status=${newStatus.displayName}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStoreSettings(
        actor: UserProfile,
        appName: String,
        tagline: String,
        logoData: String?,
        discordLink: String,
        instagramLink: String,
        supportEmail: String,
        maintenanceMode: Boolean,
        maintenanceMessage: String,
        registrationEnabled: Boolean
    ): Result<Unit> {
        val docPath = "store_settings/global"
        return try {
            val uid = requireUserId()
            val trimmedName = appName.trim()
            require(trimmedName.length in 2..30) { "App name must be 2-30 characters" }
            require(tagline.trim().length <= 100) { "Tagline must be <= 100 characters" }
            require(discordLink.trim().length <= 300) { "Discord link too long" }
            require(instagramLink.trim().length <= 300) { "Instagram link too long" }
            require(supportEmail.trim().length <= 120) { "Support email too long" }
            require(maintenanceMessage.trim().length <= 300) { "Maintenance message too long" }

            val cleanLogo = logoData?.trim()?.takeIf { it.isNotBlank() }
            val payload = mapOf(
                "appName" to trimmedName,
                "tagline" to tagline.trim(),
                "logoData" to cleanLogo,
                "discordLink" to discordLink.trim(),
                "instagramLink" to instagramLink.trim(),
                "supportEmail" to supportEmail.trim(),
                "maintenanceMode" to maintenanceMode,
                "maintenanceMessage" to maintenanceMessage.trim(),
                "registrationEnabled" to registrationEnabled,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.document(docPath).set(payload).await()
            logActivity(
                actor,
                if (maintenanceMode) "MAINTENANCE_ENABLED" else "SETTINGS_UPDATED",
                "SETTINGS",
                "global",
                "Updated store branding '$trimmedName' (maintenance=$maintenanceMode)"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun pushNotification(
        userId: String,
        title: String,
        body: String,
        category: String,
        targetId: String? = null
    ) {
        runCatching {
            val docRef = db.collection("users").document(userId).collection("notifications").document()
            val payload = mapOf(
                "title" to title.take(100),
                "body" to body.take(500),
                "category" to category.take(30),
                "read" to false,
                "targetId" to targetId?.take(128),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
        }
    }

    private suspend fun logActivity(
        actor: UserProfile,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        runCatching {
            val uid = auth.currentUser?.uid ?: return
            val docRef = db.collection("activity_logs").document()
            docRef.set(
                mapOf(
                    "storeId" to STORE_ID,
                    "actorUid" to uid,
                    "actorName" to actor.displayName.ifBlank { "Staff" }.take(60),
                    "actorRole" to actor.parsedRole.displayName.take(30),
                    "action" to action.take(60),
                    "targetType" to targetType.take(30),
                    "targetId" to targetId.take(128),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun seedStarterCatalogIfEmpty(actor: UserProfile): Result<Unit> {
        return try {
            val uid = requireUserId()
            val settingsRef = db.collection("store_settings").document("global")
            if (!settingsRef.get().await().exists()) {
                settingsRef.set(
                    mapOf(
                        "appName" to "Panel Store",
                        "tagline" to "Authorized Digital Panels & Cloud Suites",
                        "logoData" to ImageUtils.PRESET_LOGO,
                        "discordLink" to "https://discord.com/app",
                        "instagramLink" to "https://instagram.com/",
                        "supportEmail" to "support@panelstore.app",
                        "maintenanceMode" to false,
                        "maintenanceMessage" to "Panel Store is undergoing scheduled maintenance. Back soon.",
                        "registrationEnabled" to true,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val existingCategories = db.collection("categories")
                .whereEqualTo("storeId", STORE_ID)
                .get()
                .await()

            if (existingCategories.isEmpty) {
                val catCloud = db.collection("categories").document("cat_cloud_nodes")
                val catSecurity = db.collection("categories").document("cat_security")
                val catAnalytics = db.collection("categories").document("cat_analytics")

                catCloud.set(
                    mapOf(
                        "storeId" to STORE_ID,
                        "name" to "Cloud Panels",
                        "description" to "Server orchestration, auto-scaling & container dashboards",
                        "iconName" to "Cloud",
                        "sortOrder" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                catSecurity.set(
                    mapOf(
                        "storeId" to STORE_ID,
                        "name" to "Security",
                        "description" to "Zero-trust firewalls, WAF & threat mitigation panels",
                        "iconName" to "Security",
                        "sortOrder" to 2L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                catAnalytics.set(
                    mapOf(
                        "storeId" to STORE_ID,
                        "name" to "Analytics",
                        "description" to "Real-time telemetry, conversion & neural insight suites",
                        "iconName" to "Analytics",
                        "sortOrder" to 3L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val starterProducts = listOf(
                    mapOf(
                        "storeId" to STORE_ID,
                        "name" to "Aether Cloud Control Panel",
                        "shortDescription" to "Multi-region server & Docker orchestration deck",
                        "categoryId" to catCloud.id,
                        "categoryName" to "Cloud Panels",
                        "price" to 2499.0,
                        "currency" to "INR",
                        "description" to "Full-stack multi-region server management panel with live container metrics, instant SSH web console, and automated SSL provisioning.",
                        "features" to listOf(
                            "Real-time CPU, RAM & NVMe telemetry",
                            "Zero-downtime Docker & Kubernetes deploy",
                            "Automated Let's Encrypt SSL renewal",
                            "Role-based team access controls"
                        ),
                        "specifications" to listOf(
                            "Runtime: Android / Web / Linux Agent",
                            "Latency: < 15ms Edge Sync",
                            "License: Lifetime Authorized Key",
                            "Updates: Priority OTA Included"
                        ),
                        "imageData" to ImageUtils.PRESET_CLOUD,
                        "galleryImages" to listOf(ImageUtils.PRESET_CLOUD, ImageUtils.PRESET_HERO),
                        "availability" to ProductAvailability.AVAILABLE.name,
                        "featured" to true,
                        "viewCount" to 142L,
                        "enquiryCount" to 19L,
                        "assignedSellerUid" to uid,
                        "assignedSellerName" to actor.displayName.ifBlank { "Official Seller" }.take(60),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    mapOf(
                        "storeId" to STORE_ID,
                        "name" to "Vanguard Shield WAF Panel",
                        "shortDescription" to "Zero-trust firewall & DDoS telemetry console",
                        "categoryId" to catSecurity.id,
                        "categoryName" to "Security",
                        "price" to 3999.0,
                        "currency" to "INR",
                        "description" to "Enterprise-grade DDoS mitigation and application firewall panel with live geo-blocking, rate limiting, and instant audit trails.",
                        "features" to listOf(
                            "L7 bot & volumetric DDoS protection",
                            "Custom IP & ASN rule engine",
                            "Webhook alerts to Discord & Slack",
                            "99.99% edge uptime SLA"
                        ),
                        "specifications" to listOf(
                            "Mitigation: L3 / L4 / L7 Filtering",
                            "Audit Logs: 90-Day Cloud Retention",
                            "Support: 24/7 Discord & Instagram DM"
                        ),
                        "imageData" to ImageUtils.PRESET_SECURITY,
                        "galleryImages" to listOf(ImageUtils.PRESET_SECURITY, ImageUtils.PRESET_HERO),
                        "availability" to ProductAvailability.AVAILABLE.name,
                        "featured" to true,
                        "viewCount" to 98L,
                        "enquiryCount" to 14L,
                        "assignedSellerUid" to uid,
                        "assignedSellerName" to actor.displayName.ifBlank { "Official Seller" }.take(60),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    mapOf(
                        "storeId" to STORE_ID,
                        "name" to "Pulse Neural Analytics Suite",
                        "shortDescription" to "Executive funnel & revenue telemetry panel",
                        "categoryId" to catAnalytics.id,
                        "categoryName" to "Analytics",
                        "price" to 2999.0,
                        "currency" to "INR",
                        "description" to "Dark-mode executive command center for tracking user funnels, revenue velocity, and API latency across global clusters.",
                        "features" to listOf(
                            "Sub-second event ingestion pipeline",
                            "Cohort retention & revenue heatmaps",
                            "Exportable CSV & JSON audit reports",
                            "White-label branding support"
                        ),
                        "specifications" to listOf(
                            "Ingestion: 100k Events / Sec",
                            "Exports: CSV, JSON, Webhook",
                            "Release Window: Q1 Early Access"
                        ),
                        "imageData" to ImageUtils.PRESET_ANALYTICS,
                        "galleryImages" to listOf(ImageUtils.PRESET_ANALYTICS),
                        "availability" to ProductAvailability.COMING_SOON.name,
                        "featured" to true,
                        "viewCount" to 64L,
                        "enquiryCount" to 8L,
                        "assignedSellerUid" to uid,
                        "assignedSellerName" to actor.displayName.ifBlank { "Official Seller" }.take(60),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                starterProducts.forEach { prodMap ->
                    db.collection("products").document().set(prodMap).await()
                }
            }

            val existingAnnouncements = db.collection("announcements")
                .whereEqualTo("storeId", STORE_ID)
                .get()
                .await()
            if (existingAnnouncements.isEmpty) {
                db.collection("announcements").document().set(
                    mapOf(
                        "storeId" to STORE_ID,
                        "title" to "Welcome to Panel Store v2.0",
                        "message" to "All authorized digital panels include verified support and direct Discord & Instagram seller contact.",
                        "priority" to AnnouncementPriority.IMPORTANT.name,
                        "pinned" to true,
                        "authorUid" to uid,
                        "authorName" to actor.displayName.ifBlank { "Owner" }.take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_catalog")
            Result.failure(e)
        }
    }
}
