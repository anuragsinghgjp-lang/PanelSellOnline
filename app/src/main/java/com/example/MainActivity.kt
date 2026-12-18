package com.example

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.model.AccountStatus
import com.example.data.model.StoreSettings
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.StoreRepository
import com.example.ui.StoreViewModel
import com.example.ui.components.MaintenanceOverlayScreen
import com.example.ui.components.PanelImage
import com.example.ui.components.SuspendedAccountScreen
import com.example.ui.screens.AdminStaffHubScreen
import com.example.ui.screens.AnimatedSplashScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.CustomerProfileScreen
import com.example.ui.screens.CustomerSupportScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProductsCatalogScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.ElectricPurpleContainer
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PanelVaultTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.ImageUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            PanelVaultTheme {
                PanelStoreRoot()
            }
        }
    }
}

private enum class CustomerTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    STORE("Panels", Icons.Rounded.Storefront, Icons.Outlined.Storefront, "nav_store"),
    WISHLIST("Wishlist", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_wishlist"),
    SUPPORT("Support", Icons.Rounded.SupportAgent, Icons.Outlined.SupportAgent, "nav_support"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

private enum class SubScreen {
    NONE,
    PRODUCT_DETAIL,
    NOTIFICATIONS,
    ADMIN_STAFF_HUB
}

@Composable
fun PanelStoreRoot() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("panel_store_prefs", Context.MODE_PRIVATE)
    }

    var showSplash by remember { mutableStateOf(true) }
    var onboardingDone by remember { mutableStateOf(prefs.getBoolean("onboarding_done", false)) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    when {
        showSplash -> {
            AnimatedSplashScreen(onFinished = { showSplash = false })
        }
        !onboardingDone && currentUser == null -> {
            OnboardingScreen(
                onComplete = {
                    prefs.edit().putBoolean("onboarding_done", true).apply()
                    onboardingDone = true
                }
            )
        }
        currentUser == null -> {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
        else -> {
            val uid = currentUser!!.uid
            key(uid) {
                AuthenticatedAppShell(currentUserId = uid)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(StoreRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val settingsState by viewModel.storeSettings.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categories.collectAsStateWithLifecycle()
    val productsState by viewModel.products.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcements.collectAsStateWithLifecycle()
    val wishlistState by viewModel.wishlist.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val myEnquiriesState by viewModel.myEnquiries.collectAsStateWithLifecycle()
    val allEnquiriesState by viewModel.allEnquiries.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsers.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogs.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeMessage()
        }
    }

    val performSignOut: () -> Unit = {
        signOut(credentialManager = credentialManager, scope = scope)
    }

    val userProfile = (profileState as? UiState.Success)?.data
    val settings = (settingsState as? UiState.Success)?.data ?: StoreSettings()

    if (profileState is UiState.Loading || userProfile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = ElectricPurpleBright)
                Spacer(Modifier.size(12.dp))
                Text("Loading your secure workspace...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
        return
    }

    if (userProfile.parsedStatus == AccountStatus.SUSPENDED) {
        SuspendedAccountScreen(onSignOut = performSignOut)
        return
    }

    var currentTab by rememberSaveable { mutableStateOf(CustomerTab.HOME) }
    var activeSubScreen by rememberSaveable { mutableStateOf(SubScreen.NONE) }
    var selectedCategoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedProductId by rememberSaveable { mutableStateOf<String?>(null) }

    if (settings.maintenanceMode && !userProfile.parsedRole.isStaff) {
        MaintenanceOverlayScreen(
            settings = settings,
            isStaff = false,
            onOpenStaffHub = {},
            onSignOut = performSignOut
        )
        return
    }

    if (settings.maintenanceMode && userProfile.parsedRole.isStaff && activeSubScreen != SubScreen.ADMIN_STAFF_HUB) {
        MaintenanceOverlayScreen(
            settings = settings,
            isStaff = true,
            onOpenStaffHub = { activeSubScreen = SubScreen.ADMIN_STAFF_HUB },
            onSignOut = performSignOut
        )
        return
    }

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val wishlist = (wishlistState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val myEnquiries = (myEnquiriesState as? UiState.Success)?.data.orEmpty()
    val allEnquiries = (allEnquiriesState as? UiState.Success)?.data.orEmpty()
    val allUsers = (allUsersState as? UiState.Success)?.data.orEmpty()
    val activityLogs = (activityLogsState as? UiState.Success)?.data.orEmpty()

    val wishlistedIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }
    val selectedProduct = remember(products, selectedProductId) {
        products.firstOrNull { it.id == selectedProductId }
    }

    // Handle system back on sub-screens
    if (activeSubScreen != SubScreen.NONE) {
        BackHandler {
            activeSubScreen = SubScreen.NONE
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (activeSubScreen == SubScreen.NONE || activeSubScreen == SubScreen.NOTIFICATIONS) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianSurface),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PanelImage(
                                    imageData = settings.logoData ?: ImageUtils.PRESET_LOGO,
                                    contentDescription = settings.appName,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (activeSubScreen == SubScreen.NOTIFICATIONS) "Updates & Inbox" else settings.appName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            if (userProfile.parsedRole.isStaff) {
                                IconButton(
                                    onClick = { activeSubScreen = SubScreen.ADMIN_STAFF_HUB },
                                    modifier = Modifier.testTag("topbar_admin_hub_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Admin / Staff Hub",
                                        tint = ElectricPurpleBright
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    activeSubScreen = if (activeSubScreen == SubScreen.NOTIFICATIONS) {
                                        SubScreen.NONE
                                    } else {
                                        SubScreen.NOTIFICATIONS
                                    }
                                },
                                modifier = Modifier.testTag("topbar_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifCount > 0) {
                                            Badge(containerColor = ElectricPurple) {
                                                Text(unreadNotifCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Notifications,
                                        contentDescription = "Notifications"
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useNavRail && activeSubScreen == SubScreen.NONE) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        CustomerTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricPurpleBright,
                                    selectedTextColor = ElectricPurpleBright,
                                    indicatorColor = ElectricPurpleContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && activeSubScreen == SubScreen.NONE) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        CustomerTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricPurpleBright,
                                    selectedTextColor = ElectricPurpleBright,
                                    indicatorColor = ElectricPurpleContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when {
                        activeSubScreen == SubScreen.ADMIN_STAFF_HUB && userProfile.parsedRole.isStaff -> {
                            AdminStaffHubScreen(
                                actor = userProfile,
                                settings = settings,
                                categories = categories,
                                products = products,
                                announcements = announcements,
                                enquiries = allEnquiries,
                                users = allUsers,
                                activityLogs = activityLogs,
                                isBusy = isBusy,
                                onBack = { activeSubScreen = SubScreen.NONE },
                                onMessage = viewModel::showMessage,
                                onSaveProduct = { existingId, name, shortDesc, cat, price, cur, desc, feats, specs, img, gallery, avail, feat, sUid, sName, sDisc, sIg ->
                                    viewModel.saveProduct(
                                        actor = userProfile,
                                        existingId = existingId,
                                        name = name,
                                        shortDescription = shortDesc,
                                        category = cat,
                                        price = price,
                                        currency = cur,
                                        description = desc,
                                        features = feats,
                                        specifications = specs,
                                        imageData = img,
                                        galleryImages = gallery,
                                        availability = avail,
                                        featured = feat,
                                        assignedSellerUid = sUid,
                                        assignedSellerName = sName,
                                        sellerDiscordLink = sDisc,
                                        sellerInstagramLink = sIg
                                    )
                                },
                                onDeleteProduct = { viewModel.deleteProduct(userProfile, it) },
                                onSaveCategory = { id, name, desc, sort ->
                                    viewModel.saveCategory(userProfile, id, name, desc, "GridView", sort)
                                },
                                onDeleteCategory = { viewModel.deleteCategory(userProfile, it) },
                                onSaveAnnouncement = { id, title, msg, prio, pinned ->
                                    viewModel.saveAnnouncement(userProfile, id, title, msg, prio, pinned)
                                },
                                onDeleteAnnouncement = { viewModel.deleteAnnouncement(userProfile, it) },
                                onReplyEnquiry = { enq, status, reply, note ->
                                    viewModel.replyToEnquiry(userProfile, enq, status, reply, note)
                                },
                                onUpdateUserAccess = { target, role, perms, status ->
                                    viewModel.updateUserRoleAndPermissions(userProfile, target, role, perms, status)
                                },
                                onSaveStoreSettings = { appName, tagline, logoData, discord, ig, email, maint, maintMsg, reg ->
                                    viewModel.updateStoreSettings(
                                        actor = userProfile,
                                        appName = appName,
                                        tagline = tagline,
                                        logoData = logoData,
                                        discordLink = discord,
                                        instagramLink = ig,
                                        supportEmail = email,
                                        maintenanceMode = maint,
                                        maintenanceMessage = maintMsg,
                                        registrationEnabled = reg
                                    )
                                },
                                onSeedStarterCatalog = { viewModel.seedStarterCatalog(userProfile) }
                            )
                        }
                        activeSubScreen == SubScreen.PRODUCT_DETAIL && selectedProduct != null -> {
                            ProductDetailScreen(
                                product = selectedProduct,
                                allProducts = products,
                                settings = settings,
                                user = userProfile,
                                isWishlisted = wishlistedIds.contains(selectedProduct.id),
                                isBusy = isBusy,
                                onBack = { activeSubScreen = SubScreen.NONE },
                                onRecordView = viewModel::recordProductView,
                                onToggleWishlist = viewModel::toggleWishlist,
                                onProductTap = { next ->
                                    selectedProductId = next.id
                                },
                                onSubmitEnquiry = { prod, subj, msg, channel ->
                                    viewModel.submitEnquiry(userProfile, prod, subj, msg, channel)
                                },
                                onExternalLinkError = viewModel::showMessage
                            )
                        }
                        activeSubScreen == SubScreen.NOTIFICATIONS -> {
                            NotificationsScreen(
                                announcements = announcements,
                                notifications = notifications,
                                onMarkRead = viewModel::markNotificationRead,
                                onClearNotification = viewModel::clearNotification
                            )
                        }
                        else -> {
                            when (currentTab) {
                                CustomerTab.HOME -> CustomerHomeScreen(
                                    user = userProfile,
                                    settings = settings,
                                    categories = categories,
                                    products = products,
                                    announcements = announcements,
                                    wishlistedIds = wishlistedIds,
                                    onSearchTap = {
                                        selectedCategoryFilter = null
                                        currentTab = CustomerTab.STORE
                                    },
                                    onCategoryTap = { catId ->
                                        selectedCategoryFilter = catId
                                        currentTab = CustomerTab.STORE
                                    },
                                    onProductTap = { prod ->
                                        selectedProductId = prod.id
                                        activeSubScreen = SubScreen.PRODUCT_DETAIL
                                    },
                                    onToggleWishlist = viewModel::toggleWishlist,
                                    onSupportTap = { currentTab = CustomerTab.SUPPORT },
                                    onAnnouncementsTap = { activeSubScreen = SubScreen.NOTIFICATIONS }
                                )
                                CustomerTab.STORE -> ProductsCatalogScreen(
                                    categories = categories,
                                    products = products,
                                    wishlistedIds = wishlistedIds,
                                    initialCategoryId = selectedCategoryFilter,
                                    onProductTap = { prod ->
                                        selectedProductId = prod.id
                                        activeSubScreen = SubScreen.PRODUCT_DETAIL
                                    },
                                    onToggleWishlist = viewModel::toggleWishlist
                                )
                                CustomerTab.WISHLIST -> WishlistScreen(
                                    wishlist = wishlist,
                                    products = products,
                                    onProductTap = { prod ->
                                        selectedProductId = prod.id
                                        activeSubScreen = SubScreen.PRODUCT_DETAIL
                                    },
                                    onRemoveWishlist = { prod -> viewModel.toggleWishlist(prod, true) }
                                )
                                CustomerTab.SUPPORT -> CustomerSupportScreen(
                                    user = userProfile,
                                    settings = settings,
                                    enquiries = myEnquiries,
                                    isBusy = isBusy,
                                    onSubmitTicket = { subj, msg, channel ->
                                        viewModel.submitEnquiry(userProfile, null, subj, msg, channel)
                                    },
                                    onCloseTicket = viewModel::closeOwnEnquiry,
                                    onExternalError = viewModel::showMessage
                                )
                                CustomerTab.PROFILE -> CustomerProfileScreen(
                                    user = userProfile,
                                    isBusy = isBusy,
                                    onSyncVerification = { viewModel.syncEmailVerification() },
                                    onSaveProfile = { name, disc, ig, ann, enq, prod ->
                                        viewModel.updateOwnProfile(name, disc, ig, ann, enq, prod)
                                    },
                                    onOpenStaffHub = { activeSubScreen = SubScreen.ADMIN_STAFF_HUB },
                                    onSignOut = performSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
