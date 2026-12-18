package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StaffPermission(val title: String, val description: String) {
    MANAGE_PRODUCTS("Manage Products", "Add, edit, price & toggle panel stock"),
    MANAGE_CATEGORIES("Manage Categories", "Create, edit & remove store categories"),
    MANAGE_ANNOUNCEMENTS("Manage Announcements", "Post, pin & delete store updates"),
    MANAGE_SUPPORT("Customer Support", "View & reply to customer enquiries"),
    MANAGE_USERS("Manage Users & Staff", "Suspend users & assign staff roles"),
    MANAGE_ROLES("Assign Elevated Roles", "Promote Admins, Co-Owners & permissions"),
    MANAGE_SETTINGS("Store & Branding", "Edit app name, logo, links & maintenance"),
    VIEW_ANALYTICS("View Analytics", "Inspect store metrics & engagement"),
    VIEW_LOGS("Activity Logs", "Audit all staff & admin actions");

    companion object {
        fun fromString(raw: String?): StaffPermission? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class UserRole(
    val displayName: String,
    val level: Int,
    val defaultPermissions: Set<StaffPermission>
) {
    CUSTOMER("Customer", 0, emptySet()),
    SUPPORT_STAFF(
        "Support Staff",
        1,
        setOf(StaffPermission.MANAGE_SUPPORT)
    ),
    SELLER(
        "Seller",
        2,
        setOf(StaffPermission.MANAGE_PRODUCTS, StaffPermission.MANAGE_SUPPORT, StaffPermission.VIEW_ANALYTICS)
    ),
    MODERATOR(
        "Moderator",
        3,
        setOf(StaffPermission.MANAGE_ANNOUNCEMENTS, StaffPermission.MANAGE_SUPPORT, StaffPermission.VIEW_LOGS)
    ),
    ADMIN(
        "Admin",
        4,
        StaffPermission.entries.filter { it != StaffPermission.MANAGE_ROLES }.toSet()
    ),
    CO_OWNER(
        "Co-Owner",
        5,
        StaffPermission.entries.toSet()
    ),
    OWNER(
        "Owner",
        6,
        StaffPermission.entries.toSet()
    );

    val isStaff: Boolean get() = level >= 1
    val isAdminPanelEligible: Boolean get() = level >= 4

    companion object {
        fun fromString(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class AccountStatus(val displayName: String) {
    ACTIVE("Active"),
    SUSPENDED("Suspended");

    companion object {
        fun fromString(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ProductAvailability(val displayName: String) {
    AVAILABLE("Available"),
    OUT_OF_STOCK("Out of Stock"),
    COMING_SOON("Coming Soon"),
    HIDDEN("Hidden");

    companion object {
        fun fromString(raw: String?): ProductAvailability =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class AnnouncementPriority(val displayName: String) {
    INFO("Update"),
    IMPORTANT("Important"),
    ALERT("Alert");

    companion object {
        fun fromString(raw: String?): AnnouncementPriority =
            entries.firstOrNull { it.name == raw } ?: INFO
    }
}

enum class EnquiryChannel(val displayName: String) {
    IN_APP("In-App Ticket"),
    DISCORD_DM("Discord DM"),
    INSTAGRAM_DM("Instagram DM");

    companion object {
        fun fromString(raw: String?): EnquiryChannel =
            entries.firstOrNull { it.name == raw } ?: IN_APP
    }
}

enum class EnquiryStatus(val displayName: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    WAITING_FOR_CUSTOMER("Waiting for Customer"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    companion object {
        fun fromString(raw: String?): EnquiryStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val role: String = UserRole.CUSTOMER.name,
    val permissions: List<String> = emptyList(),
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val emailVerified: Boolean = false,
    val sellerDiscord: String? = null,
    val sellerInstagram: String? = null,
    val notifyAnnouncements: Boolean = true,
    val notifyEnquiries: Boolean = true,
    val notifyProducts: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromString(role)
    val parsedStatus: AccountStatus get() = AccountStatus.fromString(accountStatus)

    fun effectivePermissions(): Set<StaffPermission> {
        if (parsedStatus == AccountStatus.SUSPENDED) return emptySet()
        return when (parsedRole) {
            UserRole.OWNER, UserRole.CO_OWNER -> StaffPermission.entries.toSet()
            UserRole.ADMIN -> StaffPermission.entries.filter { it != StaffPermission.MANAGE_ROLES }.toSet()
            UserRole.CUSTOMER -> emptySet()
            else -> permissions.mapNotNull { StaffPermission.fromString(it) }.toSet()
        }
    }

    fun hasPermission(permission: StaffPermission): Boolean =
        effectivePermissions().contains(permission)
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val storeId: String = STORE_ID,
    val name: String = "",
    val description: String = "",
    val iconName: String = "GridView",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val storeId: String = STORE_ID,
    val name: String = "",
    val shortDescription: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val price: Double = 0.0,
    val currency: String = "INR",
    val description: String = "",
    val features: List<String> = emptyList(),
    val specifications: List<String> = emptyList(),
    val imageData: String? = null,
    val galleryImages: List<String> = emptyList(),
    val availability: String = ProductAvailability.AVAILABLE.name,
    val featured: Boolean = false,
    val viewCount: Long = 0L,
    val enquiryCount: Long = 0L,
    val assignedSellerUid: String? = null,
    val assignedSellerName: String? = null,
    val sellerDiscordLink: String? = null,
    val sellerInstagramLink: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedAvailability: ProductAvailability
        get() = ProductAvailability.fromString(availability)

    fun allImages(): List<String> {
        val list = mutableListOf<String>()
        if (!imageData.isNullOrBlank()) list.add(imageData)
        galleryImages.forEach { if (it.isNotBlank() && !list.contains(it)) list.add(it) }
        return list
    }
}

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val price: Double = 0.0,
    val currency: String = "INR",
    val imageData: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val read: Boolean = false,
    val targetId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val storeId: String = STORE_ID,
    val title: String = "",
    val message: String = "",
    val priority: String = AnnouncementPriority.INFO.name,
    val pinned: Boolean = false,
    val authorUid: String = "",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPriority: AnnouncementPriority
        get() = AnnouncementPriority.fromString(priority)
}

@Keep
@IgnoreExtraProperties
data class Enquiry(
    @DocumentId val id: String = "",
    val storeId: String = STORE_ID,
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val productId: String? = null,
    val productName: String? = null,
    val assignedSellerUid: String? = null,
    val subject: String = "",
    val message: String = "",
    val channel: String = EnquiryChannel.IN_APP.name,
    val status: String = EnquiryStatus.OPEN.name,
    val staffReply: String? = null,
    val internalNote: String? = null,
    val repliedByUid: String? = null,
    val repliedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedChannel: EnquiryChannel get() = EnquiryChannel.fromString(channel)
    val parsedStatus: EnquiryStatus get() = EnquiryStatus.fromString(status)
}

@Keep
@IgnoreExtraProperties
data class StoreSettings(
    @DocumentId val id: String = "global",
    val appName: String = "Panel Store",
    val tagline: String = "Authorized Digital Panels & Cloud Suites",
    val logoData: String? = null,
    val discordLink: String = "https://discord.com/app",
    val instagramLink: String = "https://instagram.com/",
    val supportEmail: String = "support@panelstore.app",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Panel Store is undergoing scheduled upgrades. Please check back shortly.",
    val registrationEnabled: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val storeId: String = STORE_ID,
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

const val STORE_ID = "panelvault_main"
const val BOOTSTRAPPED_OWNER_EMAIL = "anuragsinghgjp@gmail.com"
