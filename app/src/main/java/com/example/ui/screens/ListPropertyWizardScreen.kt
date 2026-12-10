package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import com.example.core.GlobalCatalog
import com.example.data.model.Property
import com.example.data.model.UserProfile
import com.example.data.repository.DescriptionStyle
import com.example.data.repository.ListingFactsInput
import com.example.ui.components.CountrySelectorDialog
import com.example.ui.components.PropertyCard
import com.example.ui.components.PropertyImage
import com.example.ui.components.PropertyLocationMapCard
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceSecondary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WarningRed
import com.example.ui.viewmodel.AiUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListPropertyWizardScreen(
    propertyToEdit: Property?,
    userProfile: UserProfile?,
    aiState: AiUiState,
    isBusy: Boolean,
    onBack: () -> Unit,
    onGenerateAi: (ListingFactsInput, DescriptionStyle, (String) -> Unit) -> Unit,
    onImproveAi: (ListingFactsInput, (String) -> Unit) -> Unit,
    onTranslateAi: (String, String, (String) -> Unit) -> Unit,
    onResetAi: () -> Unit,
    onPublish: (Property, isEdit: Boolean, onUpgradeRequired: (String) -> Unit) -> Unit,
    onOpenSubscriptionPlans: () -> Unit
) {
    val context = LocalContext.current
    val isEdit = propertyToEdit != null
    var step by remember(propertyToEdit?.id) { mutableIntStateOf(1) }

    var propertyType by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.propertyType ?: "House") }
    var category by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.category ?: "Rent") }
    var title by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.title.orEmpty()) }
    var country by remember(propertyToEdit?.id) {
        mutableStateOf(propertyToEdit?.country ?: userProfile?.country ?: "Kenya")
    }
    var city by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.city.orEmpty()) }
    var location by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.location.orEmpty()) }
    var address by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.address.orEmpty()) }
    var priceStr by remember(propertyToEdit?.id) {
        mutableStateOf(if (propertyToEdit != null && propertyToEdit.price > 0) propertyToEdit.price.toLong().toString() else "")
    }
    var currency by remember(propertyToEdit?.id) {
        mutableStateOf(propertyToEdit?.currency ?: userProfile?.preferredCurrency ?: "KSh")
    }
    var bedroomsStr by remember(propertyToEdit?.id) { mutableStateOf((propertyToEdit?.bedrooms ?: 2L).toString()) }
    var bathroomsStr by remember(propertyToEdit?.id) { mutableStateOf((propertyToEdit?.bathrooms ?: 2L).toString()) }
    var guestsStr by remember(propertyToEdit?.id) { mutableStateOf((propertyToEdit?.guests ?: 4L).toString()) }
    var sizeStr by remember(propertyToEdit?.id) {
        mutableStateOf(if (propertyToEdit != null && propertyToEdit.size > 0) propertyToEdit.size.toString() else "120")
    }
    var sizeUnit by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.sizeUnit ?: "sqm") }

    val initialCoords = remember(country) { GlobalCatalog.coordinatesForCountry(country) }
    var latStr by remember(propertyToEdit?.id) { mutableStateOf((propertyToEdit?.latitude ?: initialCoords.first).toString()) }
    var lngStr by remember(propertyToEdit?.id) { mutableStateOf((propertyToEdit?.longitude ?: initialCoords.second).toString()) }

    var landTenure by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.landTenure.orEmpty()) }
    var landTitleRef by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.landTitleRef.orEmpty()) }
    var landRoadAccess by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.landRoadAccess.orEmpty()) }
    var landUtilities by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.landUtilities.orEmpty()) }
    var landBoundaryGeoJson by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.landBoundaryGeoJson.orEmpty()) }

    var selectedAmenities by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.amenities?.toSet() ?: emptySet()) }
    var imageUrls by remember(propertyToEdit?.id) {
        mutableStateOf(propertyToEdit?.imageUrls ?: emptyList())
    }
    var coverImageUrl by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.coverImageUrl.orEmpty()) }
    var newImageUrlInput by remember { mutableStateOf("") }

    var ownerNotes by remember { mutableStateOf("") }
    var description by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.description.orEmpty()) }
    var selectedAiStyle by remember { mutableStateOf(DescriptionStyle.STANDARD) }
    var selectedAiLang by remember { mutableStateOf(userProfile?.preferredLanguage ?: "English") }
    var publishStatus by remember(propertyToEdit?.id) { mutableStateOf(propertyToEdit?.status ?: "published") }

    var showCountryDialog by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var upgradeRequiredMessage by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val picked = uris.map { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                uri.toString()
            }
            val merged = (imageUrls + picked).distinct().take(12)
            imageUrls = merged
            if (coverImageUrl.isBlank()) {
                coverImageUrl = merged.firstOrNull().orEmpty()
            }
        }
    }

    val isLandOrSale = category == "Land" || propertyType == "Land" || category == "Buy Property"

    fun buildCandidateProperty(): Property {
        val lat = latStr.toDoubleOrNull() ?: GlobalCatalog.coordinatesForCountry(country).first
        val lng = lngStr.toDoubleOrNull() ?: GlobalCatalog.coordinatesForCountry(country).second
        val finalImages = if (imageUrls.isEmpty()) listOf("res://img_hero_estate") else imageUrls.take(12)
        val finalCover = coverImageUrl.ifBlank { finalImages.first() }
        return (propertyToEdit ?: Property()).copy(
            ownerId = propertyToEdit?.ownerId ?: userProfile?.userId.orEmpty(),
            hostName = propertyToEdit?.hostName ?: userProfile?.greetingName().orEmpty(),
            hostRole = propertyToEdit?.hostRole ?: userProfile?.role ?: "owner",
            title = title.trim(),
            description = description.trim(),
            propertyType = propertyType,
            category = category,
            country = country,
            city = city.trim(),
            location = location.trim().ifBlank { city.trim() },
            address = address.trim().takeIf { it.isNotBlank() },
            bedrooms = if (category == "Land" || propertyType == "Land") 0L else (bedroomsStr.toLongOrNull() ?: 0L).coerceAtLeast(0L),
            bathrooms = if (category == "Land" || propertyType == "Land") 0L else (bathroomsStr.toLongOrNull() ?: 0L).coerceAtLeast(0L),
            guests = if (category == "Land" || propertyType == "Land") 0L else (guestsStr.toLongOrNull() ?: 1L).coerceAtLeast(1L),
            size = (sizeStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
            sizeUnit = sizeUnit,
            price = (priceStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
            currency = currency,
            amenities = selectedAmenities.toList(),
            imageUrls = finalImages,
            coverImageUrl = finalCover,
            status = publishStatus,
            latitude = lat.coerceIn(-90.0, 90.0),
            longitude = lng.coerceIn(-180.0, 180.0),
            landTenure = landTenure.trim().takeIf { it.isNotBlank() },
            landTitleRef = landTitleRef.trim().takeIf { it.isNotBlank() },
            landRoadAccess = landRoadAccess.trim().takeIf { it.isNotBlank() },
            landUtilities = landUtilities.trim().takeIf { it.isNotBlank() },
            landBoundaryGeoJson = landBoundaryGeoJson.trim().takeIf { it.isNotBlank() }
        )
    }

    fun buildFactsInput(): ListingFactsInput = ListingFactsInput(
        title = title,
        propertyType = propertyType,
        category = category,
        country = country,
        city = city,
        location = location,
        bedrooms = bedroomsStr.toLongOrNull() ?: 0L,
        bathrooms = bathroomsStr.toLongOrNull() ?: 0L,
        guests = guestsStr.toLongOrNull() ?: 1L,
        size = sizeStr.toDoubleOrNull() ?: 0.0,
        sizeUnit = sizeUnit,
        price = priceStr.toDoubleOrNull() ?: 0.0,
        currency = currency,
        amenities = selectedAmenities.toList(),
        ownerNotes = ownerNotes,
        existingDescription = description
    )

    val stepTitles = listOf(
        "Property Type",
        "Category",
        "Basic & Land Details",
        "Amenities",
        "Photos (Up to 12)",
        "AI Description Studio",
        "Live Preview",
        "Publish Listing"
    )

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEdit) "Edit Listing" else "List Your Property",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Step $step of 8 • ${stepTitles[step - 1]}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        },
        bottomBar = {
            Surface(color = SurfaceDark, border = BorderStroke(1.dp, BorderSubtle)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = {
                                validationError = null
                                step -= 1
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Back") }
                    }
                    if (step < 8) {
                        Button(
                            onClick = {
                                validationError = null
                                if (step == 3) {
                                    if (title.trim().length < 3 || city.trim().isEmpty() || location.trim().isEmpty()) {
                                        validationError = "Please enter title (3+ chars), city, and neighborhood/location."
                                        return@Button
                                    }
                                    if ((priceStr.toDoubleOrNull() ?: -1.0) <= 0.0) {
                                        validationError = "Please enter a valid price greater than 0."
                                        return@Button
                                    }
                                }
                                if (step == 6 && description.trim().length < 10) {
                                    validationError = "Description must be at least 10 characters (try AI Generate above!)."
                                    return@Button
                                }
                                step += 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wizard_next_btn")
                        ) { Text("Continue", fontWeight = FontWeight.Bold) }
                    } else {
                        Button(
                            onClick = {
                                val candidate = buildCandidateProperty()
                                if (candidate.title.length < 3 || candidate.city.isBlank() || candidate.description.length < 10) {
                                    validationError = "Check Step 3 & Step 6: Title (3+ chars), City, and Description (10+ chars) are required."
                                    return@Button
                                }
                                onPublish(candidate, isEdit) { msg ->
                                    upgradeRequiredMessage = msg
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wizard_publish_btn")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ObsidianBg)
                            } else {
                                Text(if (isEdit) "Save Changes" else "Publish Now", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LinearProgressIndicator(
                    progress = { step / 8f },
                    color = EmeraldPrimary,
                    trackColor = SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            if (validationError != null) {
                item {
                    Surface(color = WarningRed.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp)) {
                        Text(validationError!!, color = WarningRed, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            when (step) {
                1 -> {
                    item {
                        Text("What kind of property is this?", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlobalCatalog.propertyTypes.forEach { type ->
                                val active = propertyType == type
                                FilterChip(
                                    selected = active,
                                    onClick = { propertyType = type },
                                    label = { Text(type) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary,
                                        selectedLabelColor = ObsidianBg
                                    )
                                )
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Text("Choose listing category", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    }
                    GlobalCatalog.categories.forEach { cat ->
                        val desc = when (cat) {
                            "Rent" -> "Monthly residential or commercial leasing."
                            "Vacation" -> "Nightly stays & retreats with instant booking calendar."
                            "Outings" -> "Day retreats, pools, event villas, and experiences."
                            "Land" -> "Plots, acreage, agricultural, or development land."
                            else -> "Direct purchase of residential or commercial property."
                        }
                        item {
                            val selected = category == cat
                            Surface(
                                color = if (selected) EmeraldPrimary.copy(alpha = 0.16f) else SurfaceDark,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (selected) EmeraldPrimary else BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { category = cat }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat, style = MaterialTheme.typography.titleMedium, color = if (selected) MintAccent else TextPrimary)
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    }
                                    if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Property Title *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wizard_title_input")
                        )
                    }
                    item {
                        OutlinedButton(onClick = { showCountryDialog = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("${GlobalCatalog.flagForCountry(country)} Country: $country")
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text("City *") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = location,
                                onValueChange = { location = it },
                                label = { Text("Area / Estate *") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Street Address (kept private until booking)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = priceStr,
                                onValueChange = { priceStr = it.filter { c -> c.isDigit() || c == '.' } },
                                label = {
                                    Text(
                                        when (category) {
                                            "Vacation", "Outings" -> "Price / Night *"
                                            "Rent" -> "Price / Month *"
                                            else -> "Asking Price *"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.weight(2f)
                            )
                            OutlinedTextField(
                                value = currency,
                                onValueChange = { currency = it.take(6) },
                                label = { Text("Currency") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (category != "Land" && propertyType != "Land") {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = bedroomsStr,
                                    onValueChange = { bedroomsStr = it.filter(Char::isDigit) },
                                    label = { Text("Beds") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = bathroomsStr,
                                    onValueChange = { bathroomsStr = it.filter(Char::isDigit) },
                                    label = { Text("Baths") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = guestsStr,
                                    onValueChange = { guestsStr = it.filter(Char::isDigit) },
                                    label = { Text("Guests") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = sizeStr,
                                onValueChange = { sizeStr = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Size") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1.4f)) {
                                GlobalCatalog.sizeUnits.forEach { u ->
                                    FilterChip(
                                        selected = sizeUnit == u,
                                        onClick = { sizeUnit = u },
                                        label = { Text(u) }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = latStr,
                                onValueChange = { latStr = it },
                                label = { Text("Latitude") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = lngStr,
                                onValueChange = { lngStr = it },
                                label = { Text("Longitude") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (isLandOrSale) {
                        item {
                            Text("Land & Title Specifications", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                        }
                        item {
                            OutlinedTextField(
                                value = landTenure,
                                onValueChange = { landTenure = it },
                                label = { Text("Tenure (e.g. Freehold / 99-yr Leasehold)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = landTitleRef,
                                onValueChange = { landTitleRef = it },
                                label = { Text("Title / Deed Reference") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = landRoadAccess,
                                    onValueChange = { landRoadAccess = it },
                                    label = { Text("Road Access") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = landUtilities,
                                    onValueChange = { landUtilities = it },
                                    label = { Text("Utilities") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = landBoundaryGeoJson,
                                onValueChange = { landBoundaryGeoJson = it },
                                label = { Text("Boundary GeoJSON Coordinates (optional)") },
                                placeholder = { Text("[[lat1, lng1], [lat2, lng2], [lat3, lng3]]") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                4 -> {
                    item {
                        Text("Select Verified Amenities", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Only select amenities actually available on site.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlobalCatalog.amenities.forEach { amenity ->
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
                5 -> {
                    item {
                        Text("Property Gallery (${imageUrls.size} / 12)", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_photos_btn")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Choose Photos from Device", fontWeight = FontWeight.Bold)
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newImageUrlInput,
                                onValueChange = { newImageUrlInput = it },
                                label = { Text("Or paste HTTPS image URL") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val trimmed = newImageUrlInput.trim()
                                    if (trimmed.isNotBlank() && imageUrls.size < 12) {
                                        imageUrls = (imageUrls + trimmed).distinct()
                                        if (coverImageUrl.isBlank()) coverImageUrl = trimmed
                                        newImageUrlInput = ""
                                    }
                                }
                            ) { Text("Add") }
                        }
                    }
                    if (imageUrls.isNotEmpty()) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(imageUrls) { idx, uri ->
                                    val isCover = coverImageUrl == uri || (coverImageUrl.isBlank() && idx == 0)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box {
                                            PropertyImage(
                                                imageRef = uri,
                                                contentDescription = "Selected photo ${idx + 1}",
                                                modifier = Modifier
                                                    .size(110.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(
                                                        width = if (isCover) 2.dp else 1.dp,
                                                        color = if (isCover) GoldAccent else BorderSubtle,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable { coverImageUrl = uri }
                                            )
                                            IconButton(
                                                onClick = {
                                                    imageUrls = imageUrls - uri
                                                    if (coverImageUrl == uri) coverImageUrl = imageUrls.firstOrNull().orEmpty()
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(32.dp)
                                                    .background(ObsidianBg.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = TextPrimary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(
                                            text = if (isCover) "Cover Photo" else "Tap for Cover",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCover) GoldAccent else TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                6 -> {
                    item {
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GoldAccent)
                                    Text("Gemini AI Copy Studio", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                                }
                                Text(
                                    text = "Strictly grounded in the property facts you provided — never invents bedrooms, views, or title claims.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                                OutlinedTextField(
                                    value = ownerNotes,
                                    onValueChange = { ownerNotes = it },
                                    label = { Text("Special Owner Highlights (optional)") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    DescriptionStyle.entries.forEach { s ->
                                        FilterChip(
                                            selected = selectedAiStyle == s,
                                            onClick = { selectedAiStyle = s },
                                            label = { Text(s.label) }
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onGenerateAi(buildFactsInput(), selectedAiStyle) { generated ->
                                                description = generated
                                            }
                                        },
                                        enabled = aiState !is AiUiState.Loading,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                                        modifier = Modifier.testTag("ai_generate_btn")
                                    ) { Text("Generate") }
                                    OutlinedButton(
                                        onClick = {
                                            onImproveAi(buildFactsInput()) { improved ->
                                                description = improved
                                            }
                                        },
                                        enabled = aiState !is AiUiState.Loading && description.trim().length >= 10
                                    ) { Text("Improve") }
                                    OutlinedButton(
                                        onClick = {
                                            onTranslateAi(description, selectedAiLang) { translated ->
                                                description = translated
                                            }
                                        },
                                        enabled = aiState !is AiUiState.Loading && description.trim().length >= 10
                                    ) {
                                        Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("To $selectedAiLang")
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GlobalCatalog.languages.forEach { lang ->
                                        FilterChip(
                                            selected = selectedAiLang == lang,
                                            onClick = { selectedAiLang = lang },
                                            label = { Text(lang) }
                                        )
                                    }
                                }
                                when (aiState) {
                                    is AiUiState.Loading -> {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = GoldAccent)
                                            Text("Drafting verified listing copy...", color = GoldAccent, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    is AiUiState.Error -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(aiState.message, color = WarningRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            TextButton(onClick = onResetAi) { Text("Dismiss") }
                                        }
                                    }
                                    is AiUiState.Success -> {
                                        Text("AI draft applied below. Review every fact before publishing.", color = MintAccent, style = MaterialTheme.typography.bodySmall)
                                    }
                                    AiUiState.Idle -> Unit
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Property Description * (min 10 characters)") },
                            minLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wizard_description_input")
                        )
                    }
                }
                7 -> {
                    val previewProp = buildCandidateProperty()
                    item {
                        Text("Marketplace Card Preview", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                    }
                    item {
                        PropertyCard(
                            property = previewProp,
                            isFavorited = false,
                            isListView = false,
                            onClick = {},
                            onToggleFavorite = {}
                        )
                    }
                    item {
                        PropertyLocationMapCard(property = previewProp)
                    }
                }
                8 -> {
                    item {
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Ready to Publish", style = MaterialTheme.typography.headlineMedium, color = GoldAccent)
                                Text(
                                    text = "Title: ${title.ifBlank { "-" }}\nCategory: $category ($propertyType)\nLocation: $location, $city, $country\nPrice: $currency $priceStr",
                                    color = TextPrimary
                                )
                                Text("Visibility Status", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("published", "draft").forEach { st ->
                                        FilterChip(
                                            selected = publishStatus == st,
                                            onClick = { publishStatus = st },
                                            label = { Text(st.replaceFirstChar { it.uppercase() }) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCountryDialog) {
        CountrySelectorDialog(
            includeAllCountries = false,
            selectedCountry = country,
            onSelect = { opt ->
                country = opt.name
                currency = opt.defaultCurrency
                latStr = opt.defaultLat.toString()
                lngStr = opt.defaultLng.toString()
                showCountryDialog = false
            },
            onDismiss = { showCountryDialog = false }
        )
    }

    if (upgradeRequiredMessage != null) {
        AlertDialog(
            onDismissRequest = { upgradeRequiredMessage = null },
            containerColor = SurfaceDark,
            title = { Text("Listing Plan Limit Reached", color = GoldAccent) },
            text = { Text(upgradeRequiredMessage!!, color = TextPrimary) },
            dismissButton = {
                TextButton(onClick = { upgradeRequiredMessage = null }) { Text("Close") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        upgradeRequiredMessage = null
                        onOpenSubscriptionPlans()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg)
                ) { Text("Upgrade Plan") }
            }
        )
    }
}
