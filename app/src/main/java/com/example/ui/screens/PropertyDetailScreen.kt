package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.BusinessEngine
import com.example.core.GlobalCatalog
import com.example.data.model.AvailabilityBlock
import com.example.data.model.Booking
import com.example.data.model.Property
import com.example.data.model.Review
import com.example.data.model.UserProfile
import com.example.ui.components.PromotionBadge
import com.example.ui.components.PropertyImage
import com.example.ui.components.PropertyLocationMapCard
import com.example.ui.components.SharePropertyDialog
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PropertyDetailScreen(
    property: Property,
    userProfile: UserProfile?,
    isFavorited: Boolean,
    availabilityBlocks: List<AvailabilityBlock>,
    reviews: List<Review>,
    guestBookingsForProperty: List<Booking>,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onBookNowClick: () -> Unit,
    onSubmitInquiry: (name: String, email: String, phone: String, message: String, onDone: () -> Unit) -> Unit,
    onSubmitReview: (booking: Booking, rating: Long, comment: String, onDone: () -> Unit) -> Unit,
    onMessage: (String) -> Unit
) {
    val images = remember(property) {
        (listOf(property.coverImageUrl) + property.imageUrls).filter { it.isNotBlank() }.distinct()
            .ifEmpty { listOf("res://img_hero_estate") }
    }
    var fullScreenIndex by remember { mutableStateOf<Int?>(null) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }

    val eligibleBookingForReview = remember(guestBookingsForProperty, reviews, userProfile) {
        val uid = userProfile?.userId.orEmpty()
        guestBookingsForProperty.firstOrNull { booking ->
            booking.status in listOf("paid", "completed") &&
                reviews.none { it.bookingId == booking.id && it.reviewerId == uid }
        }
    }
    val promoLabel = BusinessEngine.effectivePromotionLabel(property)
    val flag = GlobalCatalog.flagForCountry(property.country)
    val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    Scaffold(
        containerColor = ObsidianBg,
        bottomBar = {
            Surface(
                color = SurfaceDark,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = BusinessEngine.formatMoney(property.price, property.currency),
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (property.category) {
                                "Vacation", "Outings" -> "Per night"
                                "Rent" -> "Per month"
                                else -> "Asking price"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    OutlinedButton(
                        onClick = { showContactDialog = true },
                        modifier = Modifier.testTag("contact_host_btn")
                    ) {
                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enquire")
                    }
                    if (property.category in listOf("Vacation", "Outings", "Rent")) {
                        Button(
                            onClick = onBookNowClick,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                            modifier = Modifier.testTag("book_now_btn")
                        ) {
                            Text("Book Now", fontWeight = FontWeight.Bold)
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
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Gallery Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    PropertyImage(
                        imageRef = images.first(),
                        contentDescription = property.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { fullScreenIndex = 0 }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(shape = CircleShape, color = ObsidianBg.copy(alpha = 0.78f)) {
                            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = CircleShape, color = ObsidianBg.copy(alpha = 0.78f)) {
                                IconButton(onClick = { showShareDialog = true }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Default.Share, contentDescription = "Share property", tint = TextPrimary)
                                }
                            }
                            Surface(shape = CircleShape, color = ObsidianBg.copy(alpha = 0.78f)) {
                                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Save property",
                                        tint = if (isFavorited) WarningRed else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .clickable { fullScreenIndex = 0 }
                    ) {
                        Text(
                            text = "View Gallery (${images.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (images.size > 1) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(images) { idx, img ->
                            PropertyImage(
                                imageRef = img,
                                contentDescription = "Photo ${idx + 1}",
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                                    .clickable { fullScreenIndex = idx }
                            )
                        }
                    }
                }
            }

            // Title & Badges
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "${property.propertyType} • ${property.category}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MintAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        if (promoLabel != null) PromotionBadge(promoLabel)
                    }
                    Text(property.title, style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                    Text(
                        text = "$flag ${property.location}, ${property.city}, ${property.country}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (property.category != "Land" && property.propertyType != "Land") {
                            Text("${property.bedrooms} Bedrooms", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                            Text("${property.bathrooms} Bathrooms", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                            Text("${property.guests} Guests", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                        if (property.size > 0) {
                            Text("${property.size} ${property.sizeUnit}", color = GoldAccent, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Description
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("About This Property", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                    Text(property.description, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            }

            // Land Legal & Plot Information (Only when supplied by owner — never invented)
            if (property.category == "Land" || property.propertyType == "Land" || !property.landTenure.isNullOrBlank()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceDark)
                            .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Land & Parcel Specifications", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                        Text("Plot Size: ${property.size} ${property.sizeUnit}", color = TextPrimary)
                        property.landTenure?.let { Text("Tenure: $it", color = TextPrimary) }
                        property.landTitleRef?.let { Text("Title / Deed Ref: $it", color = TextPrimary) }
                        property.landRoadAccess?.let { Text("Road Access: $it", color = TextPrimary) }
                        property.landUtilities?.let { Text("Utilities: $it", color = TextPrimary) }
                        if (property.landTenure.isNullOrBlank() && property.landTitleRef.isNullOrBlank()) {
                            Text("Owner did not attach title/tenure notes. Contact seller directly for due diligence.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Amenities
            if (property.amenities.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Amenities & Highlights", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            property.amenities.forEach { amenity ->
                                Surface(
                                    color = SurfaceSecondary,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BorderSubtle)
                                ) {
                                    Text(
                                        text = amenity,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MintAccent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Location Map & Boundary Plot
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    PropertyLocationMapCard(property = property)
                }
            }

            // Availability Summary
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = EmeraldPrimary)
                        Text("Availability Calendar", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    if (availabilityBlocks.isEmpty()) {
                        Text("Open availability — no blocked or reserved date ranges.", color = MintAccent, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        availabilityBlocks.take(6).forEach { blk ->
                            val startStr = dateFmt.format(Date(blk.startDateEpoch * 1000L))
                            val endStr = dateFmt.format(Date(blk.endDateEpoch * 1000L))
                            Text(
                                text = "• Unavailable: $startStr – $endStr (${if (blk.reason == "booked") "Reserved" else "Owner Blocked"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningRed
                            )
                        }
                    }
                }
            }

            // Host Card
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = GoldAccent)
                        }
                        Column {
                            Text("Hosted by ${property.hostName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Verified ${property.hostRole.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.bodySmall, color = MintAccent)
                        }
                    }
                    OutlinedButton(onClick = { showContactDialog = true }) { Text("Contact") }
                }
            }

            // Reviews Section
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Guest Reviews", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text(
                                text = if (reviews.isEmpty()) "No reviews yet"
                                else "${"%.1f".format(reviews.map { it.rating }.average())} ★ across ${reviews.size} verified stay(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldAccent
                            )
                        }
                        if (eligibleBookingForReview != null) {
                            Button(
                                onClick = { showReviewDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg)
                            ) { Text("Leave Review") }
                        }
                    }

                    if (reviews.isNotEmpty()) {
                        for (star in 5 downTo 1) {
                            val count = reviews.count { it.rating.toInt() == star }
                            val ratio = count.toFloat() / reviews.size.toFloat()
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("$star★", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.width(24.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = GoldAccent,
                                    trackColor = SurfaceElevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Text("$count", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                        HorizontalDivider(color = BorderSubtle)
                        reviews.forEach { rev ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(rev.reviewerName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${"★".repeat(rev.rating.toInt())}", color = GoldAccent)
                                }
                                Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            }
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }

    // Full-screen Image Viewer
    if (fullScreenIndex != null) {
        var activeIdx by remember(fullScreenIndex) { mutableStateOf(fullScreenIndex ?: 0) }
        Dialog(
            onDismissRequest = { fullScreenIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                PropertyImage(
                    imageRef = images[activeIdx.coerceIn(0, images.lastIndex)],
                    contentDescription = "Full screen view",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { fullScreenIndex = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close viewer", tint = TextPrimary)
                }
                if (images.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(onClick = { activeIdx = (activeIdx - 1 + images.size) % images.size }) { Text("Prev") }
                        Text("${activeIdx + 1} / ${images.size}", color = TextPrimary, modifier = Modifier.align(Alignment.CenterVertically))
                        OutlinedButton(onClick = { activeIdx = (activeIdx + 1) % images.size }) { Text("Next") }
                    }
                }
            }
        }
    }

    // Contact Host / Enquiry Dialog
    if (showContactDialog) {
        var name by remember { mutableStateOf(userProfile?.greetingName().orEmpty()) }
        var email by remember { mutableStateOf(userProfile?.email.orEmpty()) }
        var phone by remember { mutableStateOf(userProfile?.phone.orEmpty()) }
        var message by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Contact ${property.hostName}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Your Name") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (optional)") }, singleLine = true)
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message / Questions") },
                        minLines = 3,
                        maxLines = 5
                    )
                    if (error != null) Text(error!!, color = WarningRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            dismissButton = { TextButton(onClick = { showContactDialog = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank() || email.isBlank() || message.trim().length < 5) {
                            error = "Please enter your name, email, and a message (min 5 characters)."
                        } else {
                            onSubmitInquiry(name, email, phone, message) {
                                showContactDialog = false
                            }
                        }
                    }
                ) { Text("Send Enquiry") }
            }
        )
    }

    // Leave Verified Review Dialog
    if (showReviewDialog && eligibleBookingForReview != null) {
        var rating by remember { mutableLongStateOf(5L) }
        var comment by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Review Your Stay", color = GoldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (s in 1L..5L) {
                            IconButton(onClick = { rating = s }) {
                                Icon(
                                    imageVector = if (s <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "$s stars",
                                    tint = GoldAccent
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Share your experience") },
                        minLines = 3
                    )
                    if (error != null) Text(error!!, color = WarningRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            dismissButton = { TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        if (comment.trim().length < 3) {
                            error = "Please write at least 3 characters."
                        } else {
                            onSubmitReview(eligibleBookingForReview, rating, comment) {
                                showReviewDialog = false
                            }
                        }
                    }
                ) { Text("Publish Review") }
            }
        )
    }

    if (showShareDialog) {
        SharePropertyDialog(
            property = property,
            onMessage = onMessage,
            onDismiss = { showShareDialog = false }
        )
    }
}
