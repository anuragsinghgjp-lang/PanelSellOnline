package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.Category
import com.example.data.model.EnquiryChannel
import com.example.data.model.Product
import com.example.data.model.ProductAvailability
import com.example.data.model.StoreSettings
import com.example.data.model.UserProfile
import com.example.ui.PriceSort
import com.example.ui.components.AnnouncementPriorityBadge
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PanelImage
import com.example.ui.components.formatPrice
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.ElectricPurpleContainer
import com.example.ui.theme.InstagramMagenta
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.ImageUtils
import com.example.util.IntentUtils

@Composable
fun CustomerHomeScreen(
    user: UserProfile,
    settings: StoreSettings,
    categories: List<Category>,
    products: List<Product>,
    announcements: List<Announcement>,
    wishlistedIds: Set<String>,
    onSearchTap: () -> Unit,
    onCategoryTap: (String) -> Unit,
    onProductTap: (Product) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
    onSupportTap: () -> Unit,
    onAnnouncementsTap: () -> Unit
) {
    val visibleProducts = remember(products) {
        products.filter { it.parsedAvailability != ProductAvailability.HIDDEN }
    }
    val featuredProducts = remember(visibleProducts) {
        visibleProducts.filter { it.featured }.ifEmpty { visibleProducts.take(4) }
    }
    val popularProducts = remember(visibleProducts) {
        visibleProducts.sortedByDescending { it.viewCount + it.enquiryCount * 3 }.take(6)
    }
    val latestProducts = remember(visibleProducts) {
        visibleProducts.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(6)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Hero Banner + Welcome
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.35f))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    PanelImage(
                        imageData = ImageUtils.PRESET_HERO,
                        contentDescription = "${settings.appName} Showcase",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ObsidianVoid.copy(alpha = 0.25f),
                                        ObsidianVoid.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Welcome back, ${user.displayName.substringBefore(" ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricPurpleBright
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = settings.appName,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = settings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Quick Search Bar
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onSearchTap)
                    .testTag("home_search_shortcut"),
                color = ObsidianSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = ElectricPurpleBright)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Search digital panels, features, sellers...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }
        }

        // Special Announcements Banner
        if (announcements.isNotEmpty()) {
            item {
                val topAnnouncement = announcements.first()
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onAnnouncementsTap),
                    colors = CardDefaults.cardColors(containerColor = ElectricPurpleContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ElectricPurple.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = "Announcement", tint = ElectricPurpleBright)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnnouncementPriorityBadge(topAnnouncement.parsedPriority)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = topAnnouncement.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = topAnnouncement.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Categories Strip
        if (categories.isNotEmpty()) {
            item {
                Column {
                    Text("Categories", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onCategoryTap(cat.id) },
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, ObsidianOutline),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.GridView,
                                        contentDescription = cat.name,
                                        tint = ElectricPurpleBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(cat.name, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Featured Panels
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Featured Panels", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onSearchTap) {
                        Text("See All", color = ElectricPurpleBright)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (featuredProducts.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Storefront,
                        title = "Catalog Launching Soon",
                        subtitle = "Authorized digital panels will appear here once published by the store owner."
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(featuredProducts, key = { it.id }) { product ->
                            val isSaved = wishlistedIds.contains(product.id)
                            FeaturedProductCard(
                                product = product,
                                isWishlisted = isSaved,
                                onToggleWishlist = { onToggleWishlist(product, isSaved) },
                                onClick = { onProductTap(product) }
                            )
                        }
                    }
                }
            }
        }

        // Popular Panels
        if (popularProducts.isNotEmpty()) {
            item {
                Text("Popular Panels", style = MaterialTheme.typography.titleLarge)
            }
            items(popularProducts.take(3), key = { "pop_${it.id}" }) { product ->
                val isSaved = wishlistedIds.contains(product.id)
                CompactProductRowCard(
                    product = product,
                    isWishlisted = isSaved,
                    onToggleWishlist = { onToggleWishlist(product, isSaved) },
                    onClick = { onProductTap(product) }
                )
            }
        }

        // Latest Panels
        if (latestProducts.isNotEmpty()) {
            item {
                Text("Recently Added", style = MaterialTheme.typography.titleLarge)
            }
            items(latestProducts.take(3), key = { "lat_${it.id}" }) { product ->
                val isSaved = wishlistedIds.contains(product.id)
                CompactProductRowCard(
                    product = product,
                    isWishlisted = isSaved,
                    onToggleWishlist = { onToggleWishlist(product, isSaved) },
                    onClick = { onProductTap(product) }
                )
            }
        }

        // Support Shortcut
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onSupportTap),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ElectricPurpleContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = "Support", tint = ElectricPurpleBright)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Need Custom Integration or Support?", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Open a ticket or DM our verified sellers anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun FeaturedProductCard(
    product: Product,
    isWishlisted: Boolean,
    onToggleWishlist: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(260.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("featured_product_${product.id}"),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(145.dp)) {
                PanelImage(
                    imageData = product.imageData,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )
                AvailabilityBadge(
                    availability = product.parsedAvailability,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Wishlist",
                        tint = if (isWishlisted) InstagramMagenta else Color.White
                    )
                }
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = product.categoryName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricPurpleBright
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = product.shortDescription.ifBlank { product.description },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatPrice(product.price, product.currency),
                        style = MaterialTheme.typography.titleLarge,
                        color = ElectricPurpleBright,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = ElectricPurpleContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "View Details",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricPurpleBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactProductRowCard(
    product: Product,
    isWishlisted: Boolean,
    onToggleWishlist: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("product_card_${product.id}"),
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
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvailabilityBadge(product.parsedAvailability)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = product.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = product.shortDescription.ifBlank { product.description },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formatPrice(product.price, product.currency),
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricPurpleBright,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onToggleWishlist) {
                Icon(
                    imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Save to wishlist",
                    tint = if (isWishlisted) InstagramMagenta else TextSecondary
                )
            }
        }
    }
}

@Composable
fun ProductsCatalogScreen(
    categories: List<Category>,
    products: List<Product>,
    wishlistedIds: Set<String>,
    initialCategoryId: String?,
    onProductTap: (Product) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember(initialCategoryId) { mutableStateOf(initialCategoryId) }
    var selectedAvailability by remember { mutableStateOf<ProductAvailability?>(null) }
    var selectedSort by remember { mutableStateOf(PriceSort.FEATURED) }
    var showSortMenu by remember { mutableStateOf(false) }

    val filteredProducts = remember(products, searchQuery, selectedCategoryId, selectedAvailability, selectedSort) {
        val visible = products.filter { it.parsedAvailability != ProductAvailability.HIDDEN }
        val queried = visible.filter { p ->
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                p.name.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                p.categoryName.lowercase().contains(q) ||
                p.features.any { it.lowercase().contains(q) }
            val matchesCat = selectedCategoryId == null || p.categoryId == selectedCategoryId
            val matchesAvail = selectedAvailability == null || p.parsedAvailability == selectedAvailability
            matchesQuery && matchesCat && matchesAvail
        }
        when (selectedSort) {
            PriceSort.FEATURED -> queried.sortedByDescending { it.featured }
            PriceSort.PRICE_LOW_HIGH -> queried.sortedBy { it.price }
            PriceSort.PRICE_HIGH_LOW -> queried.sortedByDescending { it.price }
            PriceSort.NEWEST -> queried.sortedByDescending { it.createdAt?.seconds ?: 0L }
            PriceSort.POPULAR -> queried.sortedByDescending { it.viewCount + it.enquiryCount * 3 }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search digital panels...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricPurple,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("catalog_search_input")
                )
                Spacer(Modifier.width(8.dp))
                Box {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianOutline)
                    ) {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.size(52.dp).testTag("catalog_sort_button")
                        ) {
                            Icon(Icons.Rounded.Sort, contentDescription = "Sort products", tint = ElectricPurpleBright)
                        }
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        PriceSort.entries.forEach { sort ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = sort.label,
                                        color = if (sort == selectedSort) ElectricPurpleBright else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    selectedSort = sort
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Category Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { selectedCategoryId = null },
                    label = { Text("All Categories") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricPurpleContainer,
                        selectedLabelColor = ElectricPurpleBright
                    )
                )
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                        },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricPurpleContainer,
                            selectedLabelColor = ElectricPurpleBright
                        )
                    )
                }
            }

            // Availability Filter Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    null to "Any Status",
                    ProductAvailability.AVAILABLE to "Available",
                    ProductAvailability.COMING_SOON to "Coming Soon",
                    ProductAvailability.OUT_OF_STOCK to "Out of Stock"
                ).forEach { (status, label) ->
                    FilterChip(
                        selected = selectedAvailability == status,
                        onClick = { selectedAvailability = status },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ObsidianSurfaceHigh,
                            selectedLabelColor = ElectricPurpleBright
                        )
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredProducts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Storefront,
                        title = "No Panels Found",
                        subtitle = "Try adjusting your search query, category filter, or status."
                    )
                }
            } else {
                items(filteredProducts, key = { it.id }) { product ->
                    val isSaved = wishlistedIds.contains(product.id)
                    CompactProductRowCard(
                        product = product,
                        isWishlisted = isSaved,
                        onToggleWishlist = { onToggleWishlist(product, isSaved) },
                        onClick = { onProductTap(product) }
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    allProducts: List<Product>,
    settings: StoreSettings,
    user: UserProfile,
    isWishlisted: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onRecordView: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
    onProductTap: (Product) -> Unit,
    onSubmitEnquiry: (Product, String, String, EnquiryChannel) -> Unit,
    onExternalLinkError: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(product.id) {
        onRecordView(product.id)
    }

    val context = LocalContext.current
    val images = remember(product) { product.allImages().ifEmpty { listOf("") } }
    val pagerState = rememberPagerState(pageCount = { images.size })
    val relatedProducts = remember(allProducts, product) {
        allProducts.filter {
            it.id != product.id &&
                it.categoryId == product.categoryId &&
                it.parsedAvailability != ProductAvailability.HIDDEN
        }.take(5)
    }

    var showContactSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("product_detail_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = product.categoryName,
                style = MaterialTheme.typography.titleMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(
                onClick = { onToggleWishlist(product, isWishlisted) },
                modifier = Modifier.testTag("product_detail_wishlist")
            ) {
                Icon(
                    imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Toggle wishlist",
                    tint = if (isWishlisted) InstagramMagenta else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Gallery Pager
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    PanelImage(
                        imageData = images[page],
                        contentDescription = "${product.name} preview ${page + 1}",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                AvailabilityBadge(
                    availability = product.parsedAvailability,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                )
                if (images.size > 1) {
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${images.size}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(product.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatPrice(product.price, product.currency),
                    style = MaterialTheme.typography.headlineLarge,
                    color = ElectricPurpleBright,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${product.viewCount} views", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(product.description, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)

            if (product.features.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text("Included Features", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        product.features.forEach { feat ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(feat, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            if (product.specifications.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text("Specifications", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        product.specifications.forEach { spec ->
                            Text(spec, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                    }
                }
            }

            // Seller Card
            Spacer(Modifier.height(20.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ElectricPurpleContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = "Verified Seller", tint = ElectricPurpleBright)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.assignedSellerName ?: "${settings.appName} Official Desk",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Authorized Seller • Direct Discord & Instagram DM",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (relatedProducts.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Text("Related Panels", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(relatedProducts, key = { it.id }) { related ->
                        FeaturedProductCard(
                            product = related,
                            isWishlisted = false,
                            onToggleWishlist = { onToggleWishlist(related, false) },
                            onClick = { onProductTap(related) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        // Bottom Contact Seller Bar
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianOutline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Price", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = formatPrice(product.price, product.currency),
                        style = MaterialTheme.typography.titleLarge,
                        color = ElectricPurpleBright,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = { showContactSheet = true },
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("contact_seller_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Icon(Icons.Rounded.Forum, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Contact Seller")
                }
            }
        }
    }

    if (showContactSheet) {
        val discordUrl = product.sellerDiscordLink?.takeIf { it.isNotBlank() } ?: settings.discordLink
        val instagramUrl = product.sellerInstagramLink?.takeIf { it.isNotBlank() } ?: settings.instagramLink
        var subject by remember { mutableStateOf("Enquiry: ${product.name}") }
        var message by remember { mutableStateOf("Hi, I'm interested in purchasing ${product.name} (${formatPrice(product.price, product.currency)}).") }

        ModalBottomSheet(
            onDismissRequest = { showContactSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text("Contact Seller", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Seller: ${product.assignedSellerName ?: settings.appName} • No online payment — coordinate delivery directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onSubmitEnquiry(
                                product,
                                subject,
                                "Initiated Discord DM regarding ${product.name}",
                                EnquiryChannel.DISCORD_DM
                            )
                            IntentUtils.openExternalUrl(context, discordUrl, onExternalLinkError)
                        },
                        modifier = Modifier.weight(1f).height(50.dp).testTag("discord_dm_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = DiscordBlurple),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Discord DM")
                    }
                    Button(
                        onClick = {
                            onSubmitEnquiry(
                                product,
                                subject,
                                "Initiated Instagram DM regarding ${product.name}",
                                EnquiryChannel.INSTAGRAM_DM
                            )
                            IntentUtils.openExternalUrl(context, instagramUrl, onExternalLinkError)
                        },
                        modifier = Modifier.weight(1f).height(50.dp).testTag("instagram_dm_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = InstagramMagenta),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Instagram DM")
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text("Or Send In-App Enquiry", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message to Seller (${user.displayName})") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showContactSheet = false },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onSubmitEnquiry(product, subject, message, EnquiryChannel.IN_APP)
                            showContactSheet = false
                        },
                        enabled = !isBusy && subject.trim().length >= 2 && message.trim().length >= 2,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("submit_enquiry_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                    ) {
                        Text("Send Ticket")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
