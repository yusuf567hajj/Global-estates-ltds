package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GlobalCatalog
import com.example.core.SortOption
import com.example.data.model.Favorite
import com.example.data.model.NotificationItem
import com.example.data.model.Property
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.CountrySelectorDialog
import com.example.ui.components.GlobalEstatesFooter
import com.example.ui.components.PropertyCard
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WarningRed
import com.example.ui.viewmodel.SearchFilters
import kotlin.math.ceil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeMarketplaceScreen(
    propertiesState: UiState<List<Property>>,
    filteredProperties: List<Property>,
    filters: SearchFilters,
    favorites: List<Favorite>,
    notifications: List<NotificationItem>,
    userProfile: UserProfile?,
    onUpdateFilters: ((SearchFilters) -> SearchFilters) -> Unit,
    onPropertyClick: (Property) -> Unit,
    onToggleFavorite: (Property) -> Unit,
    onListPropertyClick: () -> Unit,
    onNotificationRead: (String) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onCountryPreferred: (String) -> Unit
) {
    var showCountryDialog by remember { mutableStateOf(false) }
    var showFilterModal by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }

    val favoriteIds = remember(favorites) { favorites.map { it.propertyId }.toSet() }
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    val totalItems = filteredProperties.size
    val totalPages = ceil(totalItems / filters.pageSize.toDouble()).toInt().coerceAtLeast(1)
    val currentPage = filters.currentPage.coerceIn(1, totalPages)
    val startIndex = (currentPage - 1) * filters.pageSize
    val pageItems = remember(filteredProperties, currentPage, filters.pageSize) {
        if (startIndex >= filteredProperties.size) emptyList()
        else filteredProperties.subList(startIndex, (startIndex + filters.pageSize).coerceAtMost(filteredProperties.size))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner + Search Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(370.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_estate),
                    contentDescription = "Global Estates Luxury Hero",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    ObsidianBg.copy(alpha = 0.72f),
                                    ObsidianBg
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.global_estates_icon),
                                contentDescription = "Global Estates",
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column {
                                Text("GLOBAL ESTATES", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                                Text(
                                    text = "Welcome, ${userProfile?.greetingName() ?: "Explorer"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = onListPropertyClick,
                                border = BorderStroke(1.dp, GoldAccent),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("hero_list_property_btn")
                            ) {
                                Icon(Icons.Default.AddBusiness, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("List Property", color = GoldAccent, style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(
                                onClick = { showNotifications = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("notifications_btn")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(containerColor = EmeraldPrimary) {
                                                Text("$unreadCount", color = ObsidianBg)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = TextPrimary)
                                }
                            }
                        }
                    }

                    // Hero Heading & Search Card
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Find Your Place in the World.",
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Discover homes, vacation stays, experiences and land opportunities across the world.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(SurfaceDark.copy(alpha = 0.95f))
                                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = filters.query,
                                onValueChange = { q -> onUpdateFilters { it.copy(query = q, currentPage = 1) } },
                                placeholder = { Text("Search city, location, title...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = EmeraldPrimary) },
                                trailingIcon = {
                                    if (filters.query.isNotEmpty()) {
                                        IconButton(onClick = { onUpdateFilters { it.copy(query = "", currentPage = 1) } }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("marketplace_search_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showCountryDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("country_selector_btn")
                                ) {
                                    Text("${GlobalCatalog.flagForCountry(filters.country)} ${filters.country}", maxLines = 1)
                                }
                                Button(
                                    onClick = { showFilterModal = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated, contentColor = TextPrimary),
                                    modifier = Modifier.testTag("advanced_filter_btn")
                                ) {
                                    Icon(Icons.Default.FilterList, contentDescription = "Filters", tint = MintAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Filters")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Categories Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val cats = listOf("All") + GlobalCatalog.categories
                cats.forEach { cat ->
                    val selected = filters.category == cat
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateFilters { it.copy(category = cat, currentPage = 1) } },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = ObsidianBg,
                            containerColor = SurfaceDark,
                            labelColor = TextPrimary
                        ),
                        modifier = Modifier.testTag("category_chip_$cat")
                    )
                }
            }
        }

        // Controls Bar: Count + Sort + View Mode
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredProperties.size} properties",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextMuted
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box {
                        OutlinedButton(
                            onClick = { showSortMenu = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Sort, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(filters.sortOption.label, style = MaterialTheme.typography.labelMedium)
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            SortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        onUpdateFilters { it.copy(sortOption = option, currentPage = 1) }
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { onUpdateFilters { it.copy(gridView = !it.gridView) } },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (filters.gridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                            contentDescription = "Toggle Grid/List View",
                            tint = MintAccent
                        )
                    }
                }
            }
        }

        // Feed State
        when (propertiesState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = WarningRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = propertiesState.message,
                            color = WarningRed,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (pageItems.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("No properties match these filters", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text("Try resetting your country, category, or price filters.", color = TextMuted)
                            OutlinedButton(onClick = { onUpdateFilters { SearchFilters() } }) {
                                Text("Reset All Filters")
                            }
                        }
                    }
                } else {
                    items(pageItems, key = { it.id }) { prop ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            PropertyCard(
                                property = prop,
                                isFavorited = favoriteIds.contains(prop.id),
                                isListView = !filters.gridView,
                                onClick = { onPropertyClick(prop) },
                                onToggleFavorite = { onToggleFavorite(prop) }
                            )
                        }
                    }

                    // Pagination Controls
                    if (totalPages > 1) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onUpdateFilters { it.copy(currentPage = (currentPage - 1).coerceAtLeast(1)) } },
                                    enabled = currentPage > 1
                                ) { Text("Previous") }
                                Text("Page $currentPage of $totalPages", color = TextMuted)
                                OutlinedButton(
                                    onClick = { onUpdateFilters { it.copy(currentPage = (currentPage + 1).coerceAtMost(totalPages)) } },
                                    enabled = currentPage < totalPages
                                ) { Text("Next") }
                            }
                        }
                    }
                }
            }
        }

        // Footer
        item {
            Spacer(Modifier.height(8.dp))
            GlobalEstatesFooter(
                selectedCountry = filters.country,
                selectedLanguage = userProfile?.preferredLanguage ?: "English",
                onCountryClick = { showCountryDialog = true },
                onLanguageSelected = onLanguageSelected,
                onListPropertyClick = onListPropertyClick
            )
        }
    }

    if (showCountryDialog) {
        CountrySelectorDialog(
            includeAllCountries = true,
            selectedCountry = filters.country,
            onSelect = { opt ->
                onUpdateFilters { it.copy(country = opt.name, currentPage = 1) }
                if (opt.name != "All Countries") onCountryPreferred(opt.name)
                showCountryDialog = false
            },
            onDismiss = { showCountryDialog = false }
        )
    }

    if (showFilterModal) {
        AdvancedSearchModal(
            filters = filters,
            onApply = { updated ->
                onUpdateFilters { updated.copy(currentPage = 1) }
                showFilterModal = false
            },
            onDismiss = { showFilterModal = false }
        )
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            containerColor = SurfaceDark,
            title = { Text("Notifications", color = TextPrimary) },
            text = {
                if (notifications.isEmpty()) {
                    Text("You are all caught up — no new activity alerts.", color = TextMuted)
                } else {
                    LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notifications, key = { it.id }) { item ->
                            Surface(
                                color = if (item.read) SurfaceElevated else EmeraldPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNotificationRead(item.id) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(item.body, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNotifications = false }) { Text("Close") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedSearchModal(
    filters: SearchFilters,
    onApply: (SearchFilters) -> Unit,
    onDismiss: () -> Unit
) {
    var propertyType by remember { mutableStateOf(filters.propertyType) }
    var minPriceStr by remember { mutableStateOf(filters.minPrice?.toLong()?.toString().orEmpty()) }
    var maxPriceStr by remember { mutableStateOf(filters.maxPrice?.toLong()?.toString().orEmpty()) }
    var minBeds by remember { mutableStateOf(filters.minBedrooms) }
    var minGuests by remember { mutableStateOf(filters.minGuests) }
    var promotedOnly by remember { mutableStateOf(filters.promotedOnly) }
    var selectedAmenities by remember { mutableStateOf(filters.amenities) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Refine Global Search", color = TextPrimary) },
        text = {
            LazyColumn(
                modifier = Modifier.height(380.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Property Type", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (listOf("All") + GlobalCatalog.propertyTypes).forEach { type ->
                            FilterChip(
                                selected = propertyType == type,
                                onClick = { propertyType = type },
                                label = { Text(type) }
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minPriceStr,
                            onValueChange = { minPriceStr = it.filter(Char::isDigit) },
                            label = { Text("Min Price") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxPriceStr,
                            onValueChange = { maxPriceStr = it.filter(Char::isDigit) },
                            label = { Text("Max Price") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Min Bedrooms: $minBeds", color = TextPrimary)
                        Row {
                            TextButton(onClick = { minBeds = (minBeds - 1).coerceAtLeast(0) }) { Text("-") }
                            TextButton(onClick = { minBeds += 1 }) { Text("+") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Min Guests: $minGuests", color = TextPrimary)
                        Row {
                            TextButton(onClick = { minGuests = (minGuests - 1).coerceAtLeast(0) }) { Text("-") }
                            TextButton(onClick = { minGuests += 1 }) { Text("+") }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = promotedOnly, onCheckedChange = { promotedOnly = it })
                        Text("Promoted Listings Only", color = TextPrimary)
                    }
                }
                item {
                    Text("Amenities", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlobalCatalog.amenities.take(12).forEach { amenity ->
                            val active = amenity in selectedAmenities
                            FilterChip(
                                selected = active,
                                onClick = {
                                    selectedAmenities = if (active) selectedAmenities - amenity else selectedAmenities + amenity
                                },
                                label = { Text(amenity) }
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onApply(SearchFilters()) }) {
                Text("Reset", color = WarningRed)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        filters.copy(
                            propertyType = propertyType,
                            minPrice = minPriceStr.toDoubleOrNull(),
                            maxPrice = maxPriceStr.toDoubleOrNull(),
                            minBedrooms = minBeds,
                            minGuests = minGuests,
                            promotedOnly = promotedOnly,
                            amenities = selectedAmenities
                        )
                    )
                }
            ) { Text("Apply") }
        }
    )
}
