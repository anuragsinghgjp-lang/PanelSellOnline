package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountStatus
import com.example.data.model.ActivityLog
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.AppNotification
import com.example.data.model.Category
import com.example.data.model.Enquiry
import com.example.data.model.EnquiryChannel
import com.example.data.model.EnquiryStatus
import com.example.data.model.Product
import com.example.data.model.ProductAvailability
import com.example.data.model.StaffPermission
import com.example.data.model.StoreSettings
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WishlistItem
import com.example.data.remote.StoreRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PriceSort(val label: String) {
    FEATURED("Featured"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low"),
    NEWEST("Newest"),
    POPULAR("Most Popular")
}

class StoreViewModel(
    private val repository: StoreRepository,
    private val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(defaultError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: defaultError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        val currentUser = Firebase.auth.currentUser
        if (currentUser != null && currentUser.uid == currentUserId) {
            viewModelScope.launch {
                repository.ensureUserProfile(currentUser).onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Failed to sync user profile"
                }
            }
        }
    }

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("Failed to load profile")

    val storeSettings: StateFlow<UiState<StoreSettings>> =
        repository.observeStoreSettings()
            .toUiState("Failed to load store settings")

    val categories: StateFlow<UiState<List<Category>>> =
        repository.observeCategories()
            .toUiState("Failed to load categories")

    val products: StateFlow<UiState<List<Product>>> =
        repository.observeProducts()
            .toUiState("Failed to load products")

    val announcements: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements()
            .toUiState("Failed to load announcements")

    val wishlist: StateFlow<UiState<List<WishlistItem>>> =
        repository.observeWishlist(currentUserId)
            .toUiState("Failed to load wishlist")

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId)
            .toUiState("Failed to load notifications")

    val myEnquiries: StateFlow<UiState<List<Enquiry>>> =
        repository.observeMyEnquiries(currentUserId)
            .toUiState("Failed to load enquiries")

    @OptIn(ExperimentalCoroutinesApi::class)
    val allEnquiries: StateFlow<UiState<List<Enquiry>>> =
        userProfile
            .map { state ->
                val profile = (state as? UiState.Success)?.data
                when {
                    profile == null -> EnquiryScope.NONE
                    profile.hasPermission(StaffPermission.MANAGE_SUPPORT) -> EnquiryScope.ALL
                    profile.parsedRole == UserRole.SELLER -> EnquiryScope.SELLER
                    else -> EnquiryScope.NONE
                }
            }
            .distinctUntilChanged()
            .flatMapLatest { scope ->
                when (scope) {
                    EnquiryScope.ALL -> repository.observeAllEnquiries()
                    EnquiryScope.SELLER -> repository.observeSellerEnquiries(currentUserId)
                    EnquiryScope.NONE -> flowOf(emptyList())
                }
            }
            .toUiState("Failed to load staff enquiries")

    @OptIn(ExperimentalCoroutinesApi::class)
    val allUsers: StateFlow<UiState<List<UserProfile>>> =
        userProfile
            .map { state ->
                val profile = (state as? UiState.Success)?.data
                profile != null && (profile.hasPermission(StaffPermission.MANAGE_USERS) || profile.parsedRole.isAdminPanelEligible)
            }
            .distinctUntilChanged()
            .flatMapLatest { canManageUsers ->
                if (canManageUsers) repository.observeAllUsers() else flowOf(emptyList())
            }
            .toUiState("Failed to load users")

    @OptIn(ExperimentalCoroutinesApi::class)
    val activityLogs: StateFlow<UiState<List<ActivityLog>>> =
        userProfile
            .map { state ->
                val profile = (state as? UiState.Success)?.data
                profile != null && profile.hasPermission(StaffPermission.VIEW_LOGS)
            }
            .distinctUntilChanged()
            .flatMapLatest { canViewLogs ->
                if (canViewLogs) repository.observeActivityLogs() else flowOf(emptyList())
            }
            .toUiState("Failed to load activity logs")

    fun consumeMessage() {
        _actionMessage.value = null
    }

    fun showMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun recordProductView(productId: String) {
        viewModelScope.launch {
            repository.incrementProductView(productId)
        }
    }

    fun toggleWishlist(product: Product, currentlyWishlisted: Boolean) {
        viewModelScope.launch {
            repository.toggleWishlist(currentUserId, product, currentlyWishlisted)
                .onSuccess { added ->
                    _actionMessage.value = if (added) "Saved to wishlist" else "Removed from wishlist"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Wishlist update failed" }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notifId)
        }
    }

    fun clearNotification(notifId: String) {
        viewModelScope.launch {
            repository.clearNotification(currentUserId, notifId)
        }
    }

    fun submitEnquiry(
        user: UserProfile,
        product: Product?,
        subject: String,
        message: String,
        channel: EnquiryChannel,
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createEnquiry(user, product, subject, message, channel)
                .onSuccess { enquiryId ->
                    _actionMessage.value = "Enquiry #$enquiryId submitted"
                    onSuccess(enquiryId)
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to submit enquiry" }
            _isBusy.value = false
        }
    }

    fun closeOwnEnquiry(enquiryId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.closeOwnEnquiry(enquiryId)
                .onSuccess { _actionMessage.value = "Enquiry closed" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to close enquiry" }
            _isBusy.value = false
        }
    }

    fun updateOwnProfile(
        displayName: String,
        sellerDiscord: String?,
        sellerInstagram: String?,
        notifyAnnouncements: Boolean,
        notifyEnquiries: Boolean,
        notifyProducts: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateOwnProfile(
                uid = currentUserId,
                displayName = displayName,
                sellerDiscord = sellerDiscord,
                sellerInstagram = sellerInstagram,
                notifyAnnouncements = notifyAnnouncements,
                notifyEnquiries = notifyEnquiries,
                notifyProducts = notifyProducts
            ).onSuccess {
                _actionMessage.value = "Profile & preferences saved"
                onSuccess()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to update profile"
            }
            _isBusy.value = false
        }
    }

    fun syncEmailVerification(onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val currentUser = Firebase.auth.currentUser
            if (currentUser != null) {
                runCatching { currentUser.reload() }
                repository.ensureUserProfile(currentUser)
                    .onSuccess {
                        val verified = currentUser.isEmailVerified
                        _actionMessage.value = if (verified) "Email verified & synced" else "Email still pending verification"
                        onDone(verified)
                    }
                    .onFailure {
                        _actionMessage.value = it.localizedMessage ?: "Could not refresh status"
                        onDone(false)
                    }
            }
            _isBusy.value = false
        }
    }

    // --- Admin / Staff / Seller Operations ---

    fun saveProduct(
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
        sellerInstagramLink: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveProduct(
                actor = actor,
                existingId = existingId,
                name = name,
                shortDescription = shortDescription,
                category = category,
                price = price,
                currency = currency,
                description = description,
                features = features,
                specifications = specifications,
                imageData = imageData,
                galleryImages = galleryImages,
                availability = availability,
                featured = featured,
                assignedSellerUid = assignedSellerUid,
                assignedSellerName = assignedSellerName,
                sellerDiscordLink = sellerDiscordLink,
                sellerInstagramLink = sellerInstagramLink
            ).onSuccess {
                _actionMessage.value = if (existingId == null) "Product created" else "Product updated"
                onSuccess()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save product"
            }
            _isBusy.value = false
        }
    }

    fun deleteProduct(actor: UserProfile, product: Product) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteProduct(actor, product)
                .onSuccess { _actionMessage.value = "Product deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Delete failed" }
            _isBusy.value = false
        }
    }

    fun saveCategory(
        actor: UserProfile,
        existingId: String?,
        name: String,
        description: String,
        iconName: String,
        sortOrder: Long,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveCategory(actor, existingId, name, description, iconName, sortOrder)
                .onSuccess {
                    _actionMessage.value = if (existingId == null) "Category added" else "Category updated"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save category" }
            _isBusy.value = false
        }
    }

    fun deleteCategory(actor: UserProfile, category: Category) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteCategory(actor, category)
                .onSuccess { _actionMessage.value = "Category deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Delete failed" }
            _isBusy.value = false
        }
    }

    fun saveAnnouncement(
        actor: UserProfile,
        existingId: String?,
        title: String,
        message: String,
        priority: AnnouncementPriority,
        pinned: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveAnnouncement(actor, existingId, title, message, priority, pinned)
                .onSuccess {
                    _actionMessage.value = if (existingId == null) "Announcement published" else "Announcement updated"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save announcement" }
            _isBusy.value = false
        }
    }

    fun deleteAnnouncement(actor: UserProfile, announcement: Announcement) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteAnnouncement(actor, announcement)
                .onSuccess { _actionMessage.value = "Announcement deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Delete failed" }
            _isBusy.value = false
        }
    }

    fun replyToEnquiry(
        actor: UserProfile,
        enquiry: Enquiry,
        newStatus: EnquiryStatus,
        staffReply: String,
        internalNote: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.replyToEnquiry(actor, enquiry, newStatus, staffReply, internalNote)
                .onSuccess {
                    _actionMessage.value = "Enquiry updated"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Update failed" }
            _isBusy.value = false
        }
    }

    fun updateUserRoleAndPermissions(
        actor: UserProfile,
        targetUser: UserProfile,
        newRole: UserRole,
        newPermissions: Set<StaffPermission>,
        newStatus: AccountStatus,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateUserRoleAndPermissions(actor, targetUser, newRole, newPermissions, newStatus)
                .onSuccess {
                    _actionMessage.value = "Updated ${targetUser.displayName}'s role & permissions"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update user" }
            _isBusy.value = false
        }
    }

    fun updateStoreSettings(
        actor: UserProfile,
        appName: String,
        tagline: String,
        logoData: String?,
        discordLink: String,
        instagramLink: String,
        supportEmail: String,
        maintenanceMode: Boolean,
        maintenanceMessage: String,
        registrationEnabled: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateStoreSettings(
                actor = actor,
                appName = appName,
                tagline = tagline,
                logoData = logoData,
                discordLink = discordLink,
                instagramLink = instagramLink,
                supportEmail = supportEmail,
                maintenanceMode = maintenanceMode,
                maintenanceMessage = maintenanceMessage,
                registrationEnabled = registrationEnabled
            ).onSuccess {
                _actionMessage.value = "Store branding & settings saved"
                onSuccess()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save settings"
            }
            _isBusy.value = false
        }
    }

    fun seedStarterCatalog(actor: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedStarterCatalogIfEmpty(actor)
                .onSuccess { _actionMessage.value = "Starter catalog synced" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Seed failed" }
            _isBusy.value = false
        }
    }

    private enum class EnquiryScope { NONE, SELLER, ALL }
}
