package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.Enquiry
import com.example.data.model.EnquiryChannel
import com.example.data.model.EnquiryStatus
import com.example.data.model.Product
import com.example.data.model.ProductAvailability
import com.example.data.model.StoreSettings
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WishlistItem
import com.example.ui.components.AnnouncementPriorityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnquiryStatusBadge
import com.example.ui.components.PanelImage
import com.example.ui.components.RoleBadge
import com.example.ui.components.formatPrice
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.ElectricPurpleContainer
import com.example.ui.theme.InstagramMagenta
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.IntentUtils
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun WishlistScreen(
    wishlist: List<WishlistItem>,
    products: List<Product>,
    onProductTap: (Product) -> Unit,
    onRemoveWishlist: (Product) -> Unit
) {
    val productMap = remember(products) { products.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Saved Panels (${wishlist.size})", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
        }
        if (wishlist.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Favorite,
                    title = "Your Wishlist is Empty",
                    subtitle = "Tap the heart icon on any panel in the store to save it here for quick access."
                )
            }
        } else {
            items(wishlist, key = { it.productId }) { item ->
                val liveProduct = productMap[item.productId]
                val isHidden = liveProduct?.parsedAvailability == ProductAvailability.HIDDEN
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = liveProduct != null && !isHidden) {
                            if (liveProduct != null) onProductTap(liveProduct)
                        },
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PanelImage(
                            imageData = liveProduct?.imageData ?: item.imageData,
                            contentDescription = item.productName,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = liveProduct?.name ?: item.productName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isHidden) "Currently Unavailable" else formatPrice(
                                    liveProduct?.price ?: item.price,
                                    liveProduct?.currency ?: item.currency
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isHidden) TextMuted else ElectricPurpleBright
                            )
                        }
                        IconButton(
                            onClick = {
                                onRemoveWishlist(
                                    liveProduct ?: Product(id = item.productId, name = item.productName)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = StatusCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerSupportScreen(
    user: UserProfile,
    settings: StoreSettings,
    enquiries: List<Enquiry>,
    isBusy: Boolean,
    onSubmitTicket: (String, String, EnquiryChannel) -> Unit,
    onCloseTicket: (String) -> Unit,
    onExternalError: (String) -> Unit
) {
    val context = LocalContext.current
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Customer Support", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Submit an enquiry or reach our verified support team directly.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        // Quick Discord / Instagram Buttons
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { IntentUtils.openExternalUrl(context, settings.discordLink, onExternalError) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DiscordBlurple),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Discord Support")
                }
                Button(
                    onClick = { IntentUtils.openExternalUrl(context, settings.instagramLink, onExternalError) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = InstagramMagenta),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Instagram DM")
                }
            }
        }

        // New Ticket Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("New Support Ticket", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("support_subject_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Describe your question or request") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("support_message_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSubmitTicket(subject, message, EnquiryChannel.IN_APP)
                            subject = ""
                            message = ""
                        },
                        enabled = !isBusy && subject.trim().length >= 2 && message.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("support_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                    ) {
                        Text("Submit Ticket")
                    }
                }
            }
        }

        item {
            Text("My Enquiries (${enquiries.size})", style = MaterialTheme.typography.titleLarge)
        }

        if (enquiries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.SupportAgent,
                    title = "No Support Tickets Yet",
                    subtitle = "Enquiries sent from product pages or this form appear here with live staff replies."
                )
            }
        } else {
            items(enquiries, key = { it.id }) { enq ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${enq.id.take(8).uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            EnquiryStatusBadge(enq.parsedStatus)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(enq.subject, style = MaterialTheme.typography.titleMedium)
                        if (!enq.productName.isNullOrBlank()) {
                            Text(
                                text = "Panel: ${enq.productName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricPurpleBright
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(enq.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                        if (!enq.staffReply.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = ElectricPurpleContainer.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Reply from ${enq.repliedByName ?: "Support Staff"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricPurpleBright
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(enq.staffReply, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        if (enq.parsedStatus != EnquiryStatus.CLOSED) {
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onCloseTicket(enq.id) }) {
                                    Text("Close Ticket", color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    announcements: List<Announcement>,
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onClearNotification: (String) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        TabRow(
            selectedTabIndex = tabIndex,
            containerColor = ObsidianSurface,
            contentColor = ElectricPurpleBright
        ) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text("Announcements (${announcements.size})") }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = {
                    val unread = notifications.count { !it.read }
                    Text(if (unread > 0) "Inbox ($unread)" else "Inbox")
                }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (tabIndex == 0) {
                if (announcements.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Campaign,
                            title = "No Announcements",
                            subtitle = "Store updates, releases, and maintenance notices will appear here."
                        )
                    }
                } else {
                    items(announcements, key = { it.id }) { ann ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                            border = BorderStroke(
                                1.dp,
                                if (ann.pinned) ElectricPurple.copy(alpha = 0.5f) else ObsidianOutline
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AnnouncementPriorityBadge(ann.parsedPriority)
                                    if (ann.pinned) {
                                        Text("PINNED", style = MaterialTheme.typography.labelSmall, color = ElectricPurpleBright)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(ann.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(ann.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Posted by ${ann.authorName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            } else {
                if (notifications.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Notifications,
                            title = "Inbox Clear",
                            subtitle = "Replies to your support tickets and account updates will appear here."
                        )
                    }
                } else {
                    items(notifications, key = { it.id }) { notif ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.read) ObsidianSurface else ElectricPurpleContainer.copy(alpha = 0.35f)
                            ),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(4.dp))
                                    Text(notif.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                if (!notif.read) {
                                    IconButton(onClick = { onMarkRead(notif.id) }) {
                                        Icon(Icons.Rounded.MarkEmailRead, contentDescription = "Mark read", tint = ElectricPurpleBright)
                                    }
                                }
                                IconButton(onClick = { onClearNotification(notif.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerProfileScreen(
    user: UserProfile,
    isBusy: Boolean,
    onSyncVerification: () -> Unit,
    onSaveProfile: (String, String?, String?, Boolean, Boolean, Boolean) -> Unit,
    onOpenStaffHub: () -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember(user.displayName) { mutableStateOf(user.displayName) }
    var sellerDiscord by remember(user.sellerDiscord) { mutableStateOf(user.sellerDiscord.orEmpty()) }
    var sellerInstagram by remember(user.sellerInstagram) { mutableStateOf(user.sellerInstagram.orEmpty()) }
    var notifyAnn by remember(user.notifyAnnouncements) { mutableStateOf(user.notifyAnnouncements) }
    var notifyEnq by remember(user.notifyEnquiries) { mutableStateOf(user.notifyEnquiries) }
    var notifyProd by remember(user.notifyProducts) { mutableStateOf(user.notifyProducts) }

    val dateStr = remember(user.createdAt) {
        user.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(it)
        } ?: "Active"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Identity Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(ElectricPurpleContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!user.photoUrl.isNullOrBlank()) {
                                PanelImage(
                                    imageData = user.photoUrl,
                                    contentDescription = user.displayName,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Text(
                                    text = user.displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ElectricPurpleBright
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RoleBadge(user.parsedRole)
                                Surface(
                                    color = if (user.emailVerified) StatusEmerald.copy(alpha = 0.15f) else StatusAmber.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (user.emailVerified) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = if (user.emailVerified) StatusEmerald else StatusAmber,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (user.emailVerified) "Verified" else "Unverified",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (user.emailVerified) StatusEmerald else StatusAmber
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(onClick = onSyncVerification) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh verification status", tint = ElectricPurpleBright)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Member since $dateStr", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }

        // Staff / Admin Portal Button
        if (user.parsedRole.isStaff) {
            item {
                Button(
                    onClick = onOpenStaffHub,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("open_admin_staff_hub_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = when {
                            user.parsedRole.isAdminPanelEligible -> "Open Admin Control Center"
                            user.parsedRole == UserRole.SELLER -> "Open Seller & Staff Portal"
                            else -> "Open Staff Portal (${user.parsedRole.displayName})"
                        }
                    )
                }
            }
        }

        // Edit Profile & Preferences
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Account & Notification Settings", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (user.parsedRole == UserRole.SELLER || user.parsedRole.isStaff) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = sellerDiscord,
                            onValueChange = { sellerDiscord = it },
                            label = { Text("My Seller Discord DM URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = sellerInstagram,
                            onValueChange = { sellerInstagram = it },
                            label = { Text("My Seller Instagram DM URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    PreferenceToggleRow("Store Announcements", notifyAnn) { notifyAnn = it }
                    PreferenceToggleRow("Support & Enquiry Replies", notifyEnq) { notifyEnq = it }
                    PreferenceToggleRow("New Panel Releases", notifyProd) { notifyProd = it }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSaveProfile(
                                displayName,
                                sellerDiscord,
                                sellerInstagram,
                                notifyAnn,
                                notifyEnq,
                                notifyProd
                            )
                        },
                        enabled = !isBusy && displayName.trim().isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                    ) {
                        Text("Save Settings")
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.5f))
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = StatusCrimson)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = StatusCrimson)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = ElectricPurple)
        )
    }
}
