package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.ActivityLog
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.Category
import com.example.data.model.Enquiry
import com.example.data.model.EnquiryStatus
import com.example.data.model.Product
import com.example.data.model.ProductAvailability
import com.example.data.model.StaffPermission
import com.example.data.model.StoreSettings
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.AnnouncementPriorityBadge
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnquiryStatusBadge
import com.example.ui.components.PanelImage
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatTile
import com.example.ui.components.formatPrice
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

private enum class HubSection(val label: String) {
    OVERVIEW("Overview"),
    PRODUCTS("Panels"),
    CATEGORIES("Categories"),
    ENQUIRIES("Enquiries"),
    USERS("Users & Staff"),
    ANNOUNCEMENTS("Announcements"),
    SETTINGS("Settings & Logs")
}

@Composable
fun AdminStaffHubScreen(
    actor: UserProfile,
    settings: StoreSettings,
    categories: List<Category>,
    products: List<Product>,
    announcements: List<Announcement>,
    enquiries: List<Enquiry>,
    users: List<UserProfile>,
    activityLogs: List<ActivityLog>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
    onSaveProduct: (
        existingId: String?,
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
    ) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onSaveCategory: (existingId: String?, name: String, description: String, sortOrder: Long) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onSaveAnnouncement: (existingId: String?, title: String, message: String, priority: AnnouncementPriority, pinned: Boolean) -> Unit,
    onDeleteAnnouncement: (Announcement) -> Unit,
    onReplyEnquiry: (Enquiry, EnquiryStatus, String, String?) -> Unit,
    onUpdateUserAccess: (UserProfile, UserRole, Set<StaffPermission>, AccountStatus) -> Unit,
    onSaveStoreSettings: (
        appName: String,
        tagline: String,
        logoData: String?,
        discordLink: String,
        instagramLink: String,
        supportEmail: String,
        maintenanceMode: Boolean,
        maintenanceMessage: String,
        registrationEnabled: Boolean
    ) -> Unit,
    onSeedStarterCatalog: () -> Unit
) {
    BackHandler(onBack = onBack)

    val permissions = remember(actor) { actor.effectivePermissions() }
    val sections = remember(actor, permissions) {
        buildList {
            if (permissions.contains(StaffPermission.VIEW_ANALYTICS) || actor.parsedRole.isAdminPanelEligible) {
                add(HubSection.OVERVIEW)
            }
            if (permissions.contains(StaffPermission.MANAGE_PRODUCTS) || actor.parsedRole == UserRole.SELLER) {
                add(HubSection.PRODUCTS)
            }
            if (permissions.contains(StaffPermission.MANAGE_CATEGORIES)) {
                add(HubSection.CATEGORIES)
            }
            if (permissions.contains(StaffPermission.MANAGE_SUPPORT) || actor.parsedRole == UserRole.SELLER) {
                add(HubSection.ENQUIRIES)
            }
            if (permissions.contains(StaffPermission.MANAGE_USERS) || actor.parsedRole.isAdminPanelEligible) {
                add(HubSection.USERS)
            }
            if (permissions.contains(StaffPermission.MANAGE_ANNOUNCEMENTS)) {
                add(HubSection.ANNOUNCEMENTS)
            }
            if (permissions.contains(StaffPermission.MANAGE_SETTINGS) || permissions.contains(StaffPermission.VIEW_LOGS)) {
                add(HubSection.SETTINGS)
            }
        }.ifEmpty { listOf(HubSection.ENQUIRIES) }
    }

    var selectedTabIndex by remember(sections) { mutableIntStateOf(0) }
    val currentSection = sections.getOrElse(selectedTabIndex) { sections.first() }

    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showNewProductDialog by remember { mutableStateOf(false) }

    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }

    var editingAnnouncement by remember { mutableStateOf<Announcement?>(null) }
    var showNewAnnouncementDialog by remember { mutableStateOf(false) }

    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var replyingEnquiry by remember { mutableStateOf<Enquiry?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Hub Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("hub_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to store")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        actor.parsedRole.isAdminPanelEligible -> "Admin Command Center"
                        actor.parsedRole == UserRole.SELLER -> "Seller Dashboard"
                        else -> "Staff Portal"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${actor.displayName} • ${actor.parsedRole.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricPurpleBright
                )
            }
            RoleBadge(actor.parsedRole)
            Spacer(Modifier.width(8.dp))
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTabIndex.coerceIn(0, sections.lastIndex),
            containerColor = ObsidianSurface,
            contentColor = ElectricPurpleBright,
            edgePadding = 12.dp
        ) {
            sections.forEachIndexed { idx, section ->
                Tab(
                    selected = idx == selectedTabIndex,
                    onClick = { selectedTabIndex = idx },
                    text = { Text(section.label) }
                )
            }
        }

        when (currentSection) {
            HubSection.OVERVIEW -> OverviewTab(
                products = products,
                users = users,
                enquiries = enquiries,
                logs = activityLogs,
                actor = actor,
                onSeedStarter = onSeedStarterCatalog
            )
            HubSection.PRODUCTS -> ProductsManagementTab(
                actor = actor,
                products = products,
                categories = categories,
                onAddClick = { showNewProductDialog = true },
                onEditClick = { editingProduct = it },
                onDeleteClick = onDeleteProduct
            )
            HubSection.CATEGORIES -> CategoriesManagementTab(
                categories = categories,
                onAddClick = { showNewCategoryDialog = true },
                onEditClick = { editingCategory = it },
                onDeleteClick = onDeleteCategory
            )
            HubSection.ENQUIRIES -> EnquiriesManagementTab(
                enquiries = enquiries,
                onReplyClick = { replyingEnquiry = it }
            )
            HubSection.USERS -> UsersManagementTab(
                actor = actor,
                users = users,
                onEditUserClick = { editingUser = it }
            )
            HubSection.ANNOUNCEMENTS -> AnnouncementsManagementTab(
                announcements = announcements,
                onAddClick = { showNewAnnouncementDialog = true },
                onEditClick = { editingAnnouncement = it },
                onDeleteClick = onDeleteAnnouncement
            )
            HubSection.SETTINGS -> SettingsAndLogsTab(
                actor = actor,
                settings = settings,
                logs = activityLogs,
                isBusy = isBusy,
                onMessage = onMessage,
                onSaveSettings = onSaveStoreSettings,
                onSeedStarter = onSeedStarterCatalog
            )
        }
    }

    if (showNewProductDialog || editingProduct != null) {
        ProductEditorDialog(
            initialProduct = editingProduct,
            categories = categories,
            staffUsers = users,
            actor = actor,
            isBusy = isBusy,
            onDismiss = {
                showNewProductDialog = false
                editingProduct = null
            },
            onUploadError = onMessage,
            onSave = { name, shortDesc, cat, price, cur, desc, feats, specs, img, gallery, avail, feat, sUid, sName, sDisc, sIg ->
                onSaveProduct(
                    editingProduct?.id,
                    name,
                    shortDesc,
                    cat,
                    price,
                    cur,
                    desc,
                    feats,
                    specs,
                    img,
                    gallery,
                    avail,
                    feat,
                    sUid,
                    sName,
                    sDisc,
                    sIg
                )
                showNewProductDialog = false
                editingProduct = null
            }
        )
    }

    if (showNewCategoryDialog || editingCategory != null) {
        CategoryEditorDialog(
            initialCategory = editingCategory,
            isBusy = isBusy,
            onDismiss = {
                showNewCategoryDialog = false
                editingCategory = null
            },
            onSave = { name, desc, sort ->
                onSaveCategory(editingCategory?.id, name, desc, sort)
                showNewCategoryDialog = false
                editingCategory = null
            }
        )
    }

    if (showNewAnnouncementDialog || editingAnnouncement != null) {
        AnnouncementEditorDialog(
            initialAnnouncement = editingAnnouncement,
            isBusy = isBusy,
            onDismiss = {
                showNewAnnouncementDialog = false
                editingAnnouncement = null
            },
            onSave = { title, msg, prio, pinned ->
                onSaveAnnouncement(editingAnnouncement?.id, title, msg, prio, pinned)
                showNewAnnouncementDialog = false
                editingAnnouncement = null
            }
        )
    }

    if (editingUser != null) {
        UserRoleEditorDialog(
            actor = actor,
            targetUser = editingUser!!,
            isBusy = isBusy,
            onDismiss = { editingUser = null },
            onSave = { role, perms, status ->
                onUpdateUserAccess(editingUser!!, role, perms, status)
                editingUser = null
            }
        )
    }

    if (replyingEnquiry != null) {
        EnquiryReplyDialog(
            enquiry = replyingEnquiry!!,
            isBusy = isBusy,
            onDismiss = { replyingEnquiry = null },
            onSave = { status, reply, note ->
                onReplyEnquiry(replyingEnquiry!!, status, reply, note)
                replyingEnquiry = null
            }
        )
    }
}

@Composable
private fun OverviewTab(
    products: List<Product>,
    users: List<UserProfile>,
    enquiries: List<Enquiry>,
    logs: List<ActivityLog>,
    actor: UserProfile,
    onSeedStarter: () -> Unit
) {
    val availableCount = products.count { it.parsedAvailability == ProductAvailability.AVAILABLE }
    val outOfStockCount = products.count { it.parsedAvailability == ProductAvailability.OUT_OF_STOCK }
    val hiddenCount = products.count { it.parsedAvailability == ProductAvailability.HIDDEN }
    val staffCount = users.count { it.parsedRole.isStaff }
    val openEnquiries = enquiries.count { it.parsedStatus == EnquiryStatus.OPEN || it.parsedStatus == EnquiryStatus.IN_PROGRESS }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Registered Users", users.size.toString(), Icons.Rounded.Group, CyberCyan, Modifier.weight(1f))
                StatTile("Active Staff", staffCount.toString(), Icons.Rounded.Tune, ElectricPurpleBright, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Total Panels", products.size.toString(), Icons.Rounded.Inventory2, ElectricPurpleBright, Modifier.weight(1f))
                StatTile("Available", availableCount.toString(), Icons.Rounded.Inventory2, StatusEmerald, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Out of Stock", outOfStockCount.toString(), Icons.Rounded.VisibilityOff, StatusCrimson, Modifier.weight(1f))
                StatTile("Open Enquiries", openEnquiries.toString(), Icons.Rounded.SupportAgent, StatusAmber, Modifier.weight(1f))
            }
        }
        if (hiddenCount > 0) {
            item {
                StatTile("Hidden Drafts", hiddenCount.toString(), Icons.Rounded.VisibilityOff, TextSecondary, Modifier.fillMaxWidth())
            }
        }

        if (products.isEmpty() && actor.hasPermission(StaffPermission.MANAGE_PRODUCTS)) {
            item {
                Button(
                    onClick = onSeedStarter,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Seed Starter Panel Store Catalog")
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Recent Staff Activity", style = MaterialTheme.typography.titleLarge)
        }
        if (logs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "No Activity Logged Yet",
                    subtitle = "Product edits, role assignments, and settings changes appear here."
                )
            }
        } else {
            items(logs.take(10), key = { it.id }) { log ->
                ActivityLogCard(log)
            }
        }
    }
}

@Composable
private fun ProductsManagementTab(
    actor: UserProfile,
    products: List<Product>,
    categories: List<Category>,
    onAddClick: () -> Unit,
    onEditClick: (Product) -> Unit,
    onDeleteClick: (Product) -> Unit
) {
    val canCreate = actor.hasPermission(StaffPermission.MANAGE_PRODUCTS)
    val visibleList = remember(products, actor) {
        if (actor.hasPermission(StaffPermission.MANAGE_PRODUCTS)) {
            products
        } else {
            products.filter { it.assignedSellerUid == actor.uid || it.createdBy == actor.uid }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canCreate) {
            item {
                Button(
                    onClick = onAddClick,
                    enabled = categories.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_add_product_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (categories.isEmpty()) "Create a Category First" else "Add Digital Panel")
                }
            }
        }

        if (visibleList.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Inventory2,
                    title = "No Panels Assigned",
                    subtitle = "Panels created or assigned to your seller account appear here."
                )
            }
        } else {
            items(visibleList, key = { it.id }) { product ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PanelImage(
                            imageData = product.imageData,
                            contentDescription = product.name,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(product.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${formatPrice(product.price, product.currency)} • ${product.categoryName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricPurpleBright
                            )
                            Spacer(Modifier.height(4.dp))
                            AvailabilityBadge(product.parsedAvailability)
                        }
                        IconButton(onClick = { onEditClick(product) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit panel", tint = ElectricPurpleBright)
                        }
                        if (canCreate) {
                            IconButton(onClick = { onDeleteClick(product) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete panel", tint = StatusCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriesManagementTab(
    categories: List<Category>,
    onAddClick: () -> Unit,
    onEditClick: (Category) -> Unit,
    onDeleteClick: (Category) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onAddClick,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_add_category_button"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add Category")
            }
        }
        if (categories.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Category,
                    title = "No Categories",
                    subtitle = "Create product categories like Cloud Panels, Security, or Analytics."
                )
            }
        } else {
            items(categories, key = { it.id }) { cat ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.titleMedium)
                            Text(cat.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        IconButton(onClick = { onEditClick(cat) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit category", tint = ElectricPurpleBright)
                        }
                        IconButton(onClick = { onDeleteClick(cat) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete category", tint = StatusCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnquiriesManagementTab(
    enquiries: List<Enquiry>,
    onReplyClick: (Enquiry) -> Unit
) {
    var filterStatus by remember { mutableStateOf<EnquiryStatus?>(null) }
    val filtered = remember(enquiries, filterStatus) {
        if (filterStatus == null) enquiries else enquiries.filter { it.parsedStatus == filterStatus }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filterStatus == null,
                    onClick = { filterStatus = null },
                    label = { Text("All (${enquiries.size})") }
                )
                EnquiryStatus.entries.forEach { st ->
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = st },
                        label = { Text(st.displayName) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.SupportAgent,
                    title = "No Enquiries",
                    subtitle = "Customer enquiries and seller tickets appear here in real time."
                )
            }
        } else {
            items(filtered, key = { it.id }) { enq ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${enq.userName} • ${enq.parsedChannel.displayName}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            EnquiryStatusBadge(enq.parsedStatus)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(enq.subject, style = MaterialTheme.typography.titleMedium)
                        Text(enq.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        if (!enq.internalNote.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Internal note: ${enq.internalNote}", style = MaterialTheme.typography.labelSmall, color = StatusAmber)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { onReplyClick(enq) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Respond / Change Status")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersManagementTab(
    actor: UserProfile,
    users: List<UserProfile>,
    onEditUserClick: (UserProfile) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var staffOnly by remember { mutableStateOf(false) }

    val filtered = remember(users, search, staffOnly) {
        users.filter { u ->
            val q = search.trim().lowercase()
            val matchesQ = q.isBlank() || u.displayName.lowercase().contains(q) || u.email.lowercase().contains(q)
            val matchesStaff = !staffOnly || u.parsedRole.isStaff
            matchesQ && matchesStaff
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search users by name or email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !staffOnly, onClick = { staffOnly = false }, label = { Text("All (${users.size})") })
                FilterChip(
                    selected = staffOnly,
                    onClick = { staffOnly = true },
                    label = { Text("Staff (${users.count { it.parsedRole.isStaff }})") }
                )
            }
        }

        items(filtered, key = { it.uid }) { target ->
            val canManage = actor.parsedRole == UserRole.OWNER ||
                (actor.parsedRole == UserRole.CO_OWNER && target.parsedRole != UserRole.OWNER) ||
                (actor.hasPermission(StaffPermission.MANAGE_USERS) && target.parsedRole.level < UserRole.ADMIN.level)
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(target.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(target.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RoleBadge(target.parsedRole)
                            if (target.parsedStatus == AccountStatus.SUSPENDED) {
                                Text("SUSPENDED", style = MaterialTheme.typography.labelSmall, color = StatusCrimson)
                            }
                        }
                    }
                    if (canManage) {
                        OutlinedButton(onClick = { onEditUserClick(target) }) {
                            Text("Role / Access")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementsManagementTab(
    announcements: List<Announcement>,
    onAddClick: () -> Unit,
    onEditClick: (Announcement) -> Unit,
    onDeleteClick: (Announcement) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onAddClick,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Publish Announcement")
            }
        }
        if (announcements.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Campaign,
                    title = "No Announcements",
                    subtitle = "Create pinned updates, promos, or system alerts for customers."
                )
            }
        } else {
            items(announcements, key = { it.id }) { ann ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            AnnouncementPriorityBadge(ann.parsedPriority)
                            Spacer(Modifier.height(6.dp))
                            Text(ann.title, style = MaterialTheme.typography.titleMedium)
                            Text(ann.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onEditClick(ann) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = ElectricPurpleBright)
                        }
                        IconButton(onClick = { onDeleteClick(ann) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = StatusCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsAndLogsTab(
    actor: UserProfile,
    settings: StoreSettings,
    logs: List<ActivityLog>,
    isBusy: Boolean,
    onMessage: (String) -> Unit,
    onSaveSettings: (String, String, String?, String, String, String, Boolean, String, Boolean) -> Unit,
    onSeedStarter: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var appName by remember(settings.appName) { mutableStateOf(settings.appName) }
    var tagline by remember(settings.tagline) { mutableStateOf(settings.tagline) }
    var logoData by remember(settings.logoData) { mutableStateOf(settings.logoData) }
    var discordLink by remember(settings.discordLink) { mutableStateOf(settings.discordLink) }
    var instagramLink by remember(settings.instagramLink) { mutableStateOf(settings.instagramLink) }
    var supportEmail by remember(settings.supportEmail) { mutableStateOf(settings.supportEmail) }
    var maintenanceMode by remember(settings.maintenanceMode) { mutableStateOf(settings.maintenanceMode) }
    var maintenanceMessage by remember(settings.maintenanceMessage) { mutableStateOf(settings.maintenanceMessage) }
    var registrationEnabled by remember(settings.registrationEnabled) { mutableStateOf(settings.registrationEnabled) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ImageUtils.compressUriToDataUri(context, uri)
                    .onSuccess { logoData = it }
                    .onFailure { onMessage(it.localizedMessage ?: "Logo upload failed") }
            }
        }
    }

    val canEditSettings = actor.hasPermission(StaffPermission.MANAGE_SETTINGS)
    val canViewLogs = actor.hasPermission(StaffPermission.VIEW_LOGS)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (canEditSettings) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Branding & Contact Links", style = MaterialTheme.typography.titleLarge)

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PanelImage(
                                imageData = logoData ?: ImageUtils.PRESET_LOGO,
                                contentDescription = "Store Logo",
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                            )
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Upload App Logo")
                            }
                        }

                        OutlinedTextField(
                            value = appName,
                            onValueChange = { appName = it },
                            label = { Text("Store App Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = tagline,
                            onValueChange = { tagline = it },
                            label = { Text("Store Tagline") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = discordLink,
                            onValueChange = { discordLink = it },
                            label = { Text("Default Discord DM URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = instagramLink,
                            onValueChange = { instagramLink = it },
                            label = { Text("Default Instagram DM URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = supportEmail,
                            onValueChange = { supportEmail = it },
                            label = { Text("Support Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Maintenance Mode", style = MaterialTheme.typography.titleSmall)
                                Text("Locks store for customers while staff remain active.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Switch(
                                checked = maintenanceMode,
                                onCheckedChange = { maintenanceMode = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = StatusAmber)
                            )
                        }

                        if (maintenanceMode) {
                            OutlinedTextField(
                                value = maintenanceMessage,
                                onValueChange = { maintenanceMessage = it },
                                label = { Text("Maintenance Banner Message") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Allow New Customer Registration")
                            Switch(
                                checked = registrationEnabled,
                                onCheckedChange = { registrationEnabled = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = ElectricPurple)
                            )
                        }

                        Button(
                            onClick = {
                                val validDiscord = discordLink.isBlank() || discordLink.startsWith("http://") || discordLink.startsWith("https://")
                                val validIg = instagramLink.isBlank() || instagramLink.startsWith("http://") || instagramLink.startsWith("https://")
                                if (!validDiscord || !validIg) {
                                    onMessage("Discord and Instagram links must start with https:// or http://")
                                } else {
                                    onSaveSettings(
                                        appName,
                                        tagline,
                                        logoData,
                                        discordLink,
                                        instagramLink,
                                        supportEmail,
                                        maintenanceMode,
                                        maintenanceMessage,
                                        registrationEnabled
                                    )
                                }
                            },
                            enabled = !isBusy && appName.trim().length >= 2,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                        ) {
                            Text("Save Store Settings")
                        }

                        OutlinedButton(
                            onClick = onSeedStarter,
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sync / Seed Starter Catalog")
                        }
                    }
                }
            }
        }

        if (canViewLogs) {
            item {
                Text("Immutable Activity Audit Logs (${logs.size})", style = MaterialTheme.typography.titleLarge)
            }
            if (logs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = "No Logs Yet",
                        subtitle = "All administrative and staff changes are recorded permanently."
                    )
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    ActivityLogCard(log)
                }
            }
        }
    }
}

@Composable
private fun ActivityLogCard(log: ActivityLog) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(log.action, style = MaterialTheme.typography.labelMedium, color = ElectricPurpleBright)
                Text("${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            Spacer(Modifier.height(4.dp))
            Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
