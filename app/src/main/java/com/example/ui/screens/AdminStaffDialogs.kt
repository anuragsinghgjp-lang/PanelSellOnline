package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.Category
import com.example.data.model.Enquiry
import com.example.data.model.EnquiryStatus
import com.example.data.model.Product
import com.example.data.model.ProductAvailability
import com.example.data.model.StaffPermission
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.PanelImage
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextSecondary
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun ProductEditorDialog(
    initialProduct: Product?,
    categories: List<Category>,
    staffUsers: List<UserProfile>,
    actor: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onUploadError: (String) -> Unit,
    onSave: (
        name: String,
        shortDesc: String,
        category: Category,
        price: Double,
        currency: String,
        description: String,
        features: List<String>,
        specs: List<String>,
        imageData: String?,
        gallery: List<String>,
        availability: ProductAvailability,
        featured: Boolean,
        sellerUid: String?,
        sellerName: String?,
        sellerDiscord: String?,
        sellerInstagram: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialProduct?.name.orEmpty()) }
    var shortDesc by remember { mutableStateOf(initialProduct?.shortDescription.orEmpty()) }
    var selectedCategory by remember {
        mutableStateOf(
            categories.firstOrNull { it.id == initialProduct?.categoryId } ?: categories.firstOrNull()
        )
    }
    var showCatMenu by remember { mutableStateOf(false) }

    var priceText by remember {
        mutableStateOf(initialProduct?.price?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "1999")
    }
    var currency by remember { mutableStateOf(initialProduct?.currency?.ifBlank { "INR" } ?: "INR") }
    var description by remember { mutableStateOf(initialProduct?.description.orEmpty()) }
    var featuresText by remember { mutableStateOf(initialProduct?.features?.joinToString("\n").orEmpty()) }
    var specsText by remember { mutableStateOf(initialProduct?.specifications?.joinToString("\n").orEmpty()) }
    var imageData by remember { mutableStateOf(initialProduct?.imageData ?: ImageUtils.PRESET_CLOUD) }
    var galleryImages by remember { mutableStateOf(initialProduct?.galleryImages.orEmpty()) }
    var availability by remember { mutableStateOf(initialProduct?.parsedAvailability ?: ProductAvailability.AVAILABLE) }
    var featured by remember { mutableStateOf(initialProduct?.featured ?: false) }

    val eligibleSellers = remember(staffUsers, actor) {
        staffUsers.filter { it.parsedRole.isStaff }.ifEmpty { listOf(actor) }
    }
    var selectedSeller by remember {
        mutableStateOf(
            eligibleSellers.firstOrNull { it.uid == initialProduct?.assignedSellerUid } ?: actor
        )
    }
    var showSellerMenu by remember { mutableStateOf(false) }
    var sellerDiscord by remember { mutableStateOf(initialProduct?.sellerDiscordLink.orEmpty()) }
    var sellerInstagram by remember { mutableStateOf(initialProduct?.sellerInstagramLink.orEmpty()) }

    val mainImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ImageUtils.compressUriToDataUri(context, uri)
                    .onSuccess { imageData = it }
                    .onFailure { onUploadError(it.localizedMessage ?: "Failed to process image") }
            }
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && galleryImages.size < 4) {
            scope.launch {
                ImageUtils.compressUriToDataUri(context, uri)
                    .onSuccess { galleryImages = galleryImages + it }
                    .onFailure { onUploadError(it.localizedMessage ?: "Failed to process gallery image") }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text(if (initialProduct == null) "Add New Panel" else "Edit Panel") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Panel Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shortDesc,
                    onValueChange = { shortDesc = it },
                    label = { Text("Short Summary") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Picker
                Box {
                    OutlinedButton(
                        onClick = { showCatMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Category: ${selectedCategory?.name ?: "Create a category first"}")
                    }
                    DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCategory = cat
                                    showCatMenu = false
                                }
                            )
                        }
                    }
                }

                // Price + Currency
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("INR", "USD").forEach { cur ->
                            FilterChip(
                                selected = currency == cur,
                                onClick = { currency = cur },
                                label = { Text(cur) }
                            )
                        }
                    }
                }

                // Availability
                Text("Availability", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProductAvailability.entries.forEach { status ->
                        FilterChip(
                            selected = availability == status,
                            onClick = { availability = status },
                            label = { Text(status.displayName) }
                        )
                    }
                }

                // Featured Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Feature on Home Screen", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }

                // Main Image + Photo Picker + Presets
                Text("Product Cover Image", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PanelImage(
                        imageData = imageData,
                        contentDescription = "Preview",
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                    )
                    OutlinedButton(
                        onClick = {
                            mainImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Photo")
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ImageUtils.productPresets.forEach { (key, label) ->
                        FilterChip(
                            selected = imageData == key,
                            onClick = { imageData = key },
                            label = { Text(label) }
                        )
                    }
                }

                // Multi-image gallery
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Extra Gallery (${galleryImages.size}/4)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    TextButton(
                        onClick = {
                            galleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = galleryImages.size < 4
                    ) {
                        Text("+ Add Image")
                    }
                }
                if (galleryImages.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        galleryImages.forEachIndexed { idx, img ->
                            Box {
                                PanelImage(
                                    imageData = img,
                                    contentDescription = "Gallery $idx",
                                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                                )
                                IconButton(
                                    onClick = { galleryImages = galleryImages.filterIndexed { i, _ -> i != idx } },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = StatusCrimson, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Full Description") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = featuresText,
                    onValueChange = { featuresText = it },
                    label = { Text("Features (one per line)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = specsText,
                    onValueChange = { specsText = it },
                    label = { Text("Specifications (one per line)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Assigned Seller
                Box {
                    OutlinedButton(onClick = { showSellerMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Assigned Seller: ${selectedSeller.displayName}")
                    }
                    DropdownMenu(expanded = showSellerMenu, onDismissRequest = { showSellerMenu = false }) {
                        eligibleSellers.forEach { staff ->
                            DropdownMenuItem(
                                text = { Text("${staff.displayName} (${staff.parsedRole.displayName})") },
                                onClick = {
                                    selectedSeller = staff
                                    if (sellerDiscord.isBlank() && !staff.sellerDiscord.isNullOrBlank()) {
                                        sellerDiscord = staff.sellerDiscord
                                    }
                                    if (sellerInstagram.isBlank() && !staff.sellerInstagram.isNullOrBlank()) {
                                        sellerInstagram = staff.sellerInstagram
                                    }
                                    showSellerMenu = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = sellerDiscord,
                    onValueChange = { sellerDiscord = it },
                    label = { Text("Seller Discord Link (optional override)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sellerInstagram,
                    onValueChange = { sellerInstagram = it },
                    label = { Text("Seller Instagram Link (optional override)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val cat = selectedCategory
            val parsedPrice = priceText.toDoubleOrNull()
            Button(
                onClick = {
                    if (cat != null && parsedPrice != null) {
                        onSave(
                            name,
                            shortDesc,
                            cat,
                            parsedPrice,
                            currency,
                            description,
                            featuresText.lines().filter { it.isNotBlank() },
                            specsText.lines().filter { it.isNotBlank() },
                            imageData,
                            galleryImages,
                            availability,
                            featured,
                            selectedSeller.uid,
                            selectedSeller.displayName,
                            sellerDiscord,
                            sellerInstagram
                        )
                    }
                },
                enabled = !isBusy && cat != null && parsedPrice != null && name.trim().length >= 2 && description.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Text("Save Panel")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CategoryEditorDialog(
    initialCategory: Category?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, sortOrder: Long) -> Unit
) {
    var name by remember { mutableStateOf(initialCategory?.name.orEmpty()) }
    var description by remember { mutableStateOf(initialCategory?.description.orEmpty()) }
    var sortText by remember { mutableStateOf((initialCategory?.sortOrder ?: 1L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text(if (initialCategory == null) "New Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sortText,
                    onValueChange = { sortText = it },
                    label = { Text("Sort Order (0-1000)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val sortVal = sortText.toLongOrNull() ?: 0L
            Button(
                onClick = { onSave(name, description, sortVal.coerceIn(0L, 1000L)) },
                enabled = !isBusy && name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AnnouncementEditorDialog(
    initialAnnouncement: Announcement?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, message: String, priority: AnnouncementPriority, pinned: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initialAnnouncement?.title.orEmpty()) }
    var message by remember { mutableStateOf(initialAnnouncement?.message.orEmpty()) }
    var priority by remember { mutableStateOf(initialAnnouncement?.parsedPriority ?: AnnouncementPriority.INFO) }
    var pinned by remember { mutableStateOf(initialAnnouncement?.pinned ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text(if (initialAnnouncement == null) "Publish Announcement" else "Edit Announcement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnnouncementPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.displayName) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin to Top")
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, message, priority, pinned) },
                enabled = !isBusy && title.trim().length >= 2 && message.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun UserRoleEditorDialog(
    actor: UserProfile,
    targetUser: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (UserRole, Set<StaffPermission>, AccountStatus) -> Unit
) {
    val allowedRoles = remember(actor.parsedRole) {
        when (actor.parsedRole) {
            UserRole.OWNER -> UserRole.entries
            UserRole.CO_OWNER -> UserRole.entries.filter { it != UserRole.OWNER }
            else -> listOf(
                UserRole.CUSTOMER,
                UserRole.SUPPORT_STAFF,
                UserRole.SELLER,
                UserRole.MODERATOR
            )
        }
    }
    var selectedRole by remember { mutableStateOf(targetUser.parsedRole) }
    var selectedPermissions by remember {
        mutableStateOf(targetUser.effectivePermissions())
    }
    var selectedStatus by remember { mutableStateOf(targetUser.parsedStatus) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Manage ${targetUser.displayName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(targetUser.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                Text("Account Status", style = MaterialTheme.typography.labelMedium, color = ElectricPurpleBright)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccountStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.displayName) }
                        )
                    }
                }

                Text("Assigned Role", style = MaterialTheme.typography.labelMedium, color = ElectricPurpleBright)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    allowedRoles.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { r ->
                                FilterChip(
                                    selected = selectedRole == r,
                                    onClick = {
                                        selectedRole = r
                                        selectedPermissions = r.defaultPermissions
                                    },
                                    label = { Text(r.displayName) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                if (selectedRole.isStaff) {
                    Text("Custom Permissions", style = MaterialTheme.typography.labelMedium, color = ElectricPurpleBright)
                    StaffPermission.entries.forEach { perm ->
                        val canGrant = actor.parsedRole == UserRole.OWNER ||
                            (actor.parsedRole == UserRole.CO_OWNER && perm != StaffPermission.MANAGE_ROLES) ||
                            (perm != StaffPermission.MANAGE_ROLES && perm != StaffPermission.MANAGE_SETTINGS)
                        Surface(
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = selectedPermissions.contains(perm),
                                    enabled = canGrant,
                                    onCheckedChange = { checked ->
                                        selectedPermissions = if (checked) {
                                            selectedPermissions + perm
                                        } else {
                                            selectedPermissions - perm
                                        }
                                    }
                                )
                                Column {
                                    Text(perm.title, style = MaterialTheme.typography.titleSmall)
                                    Text(perm.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedRole, selectedPermissions, selectedStatus) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Text("Save Access")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EnquiryReplyDialog(
    enquiry: Enquiry,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (EnquiryStatus, String, String?) -> Unit
) {
    var status by remember { mutableStateOf(enquiry.parsedStatus) }
    var reply by remember { mutableStateOf(enquiry.staffReply.orEmpty()) }
    var internalNote by remember { mutableStateOf(enquiry.internalNote.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Ticket #${enquiry.id.take(8).uppercase()}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("From: ${enquiry.userName} (${enquiry.userEmail})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(enquiry.subject, style = MaterialTheme.typography.titleMedium)
                Text(enquiry.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                Text("Update Status", style = MaterialTheme.typography.labelMedium, color = ElectricPurpleBright)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EnquiryStatus.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { st ->
                                FilterChip(
                                    selected = status == st,
                                    onClick = { status = st },
                                    label = { Text(st.displayName) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text("Customer Reply (sent as notification)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = internalNote,
                    onValueChange = { internalNote = it },
                    label = { Text("Internal Staff Note (hidden from customer)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, reply, internalNote.takeIf { it.isNotBlank() }) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Text("Update Ticket")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
