package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.BusinessEngine
import com.example.core.GlobalCatalog
import com.example.data.model.Booking
import com.example.data.model.Favorite
import com.example.data.model.Inquiry
import com.example.data.model.Payment
import com.example.data.model.Property
import com.example.data.model.UserProfile
import com.example.ui.components.CountrySelectorDialog
import com.example.ui.components.PropertyImage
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedPropertiesScreen(
    favorites: List<Favorite>,
    allProperties: List<Property>,
    onOpenProperty: (String) -> Unit,
    onRemoveFavorite: (Property) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Saved Properties", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
            Text("${favorites.size} favorite estate(s)", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        if (favorites.isEmpty()) {
            item {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(36.dp))
                        Text("No saved properties yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Tap the heart icon on any listing to save it here.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            items(favorites, key = { it.propertyId }) { fav ->
                val prop = allProperties.firstOrNull { it.id == fav.propertyId }
                Surface(
                    onClick = { onOpenProperty(fav.propertyId) },
                    color = SurfaceDark,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PropertyImage(
                            imageRef = fav.coverImage,
                            contentDescription = fav.propertyTitle,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(fav.propertyTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${fav.propertyCity}, ${fav.propertyCountry}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            Text(
                                text = BusinessEngine.formatMoney(fav.propertyPrice, fav.propertyCurrency),
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldAccent
                            )
                        }
                        if (prop != null) {
                            IconButton(onClick = { onRemoveFavorite(prop) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove saved", tint = WarningRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MyTripsScreen(
    bookings: List<Booking>,
    payments: List<Payment>,
    sentInquiries: List<Inquiry>,
    allProperties: List<Property>,
    onOpenProperty: (String) -> Unit,
    onPayBooking: (Booking) -> Unit,
    onCancelBooking: (Booking) -> Unit,
    onSubmitReview: (Property, Booking, Long, String, () -> Unit) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var reviewBookingTarget by remember { mutableStateOf<Booking?>(null) }
    val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Trips & Activity", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
            Text("Track your reservations, receipts, and enquiries", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = SurfaceDark, contentColor = EmeraldPrimary) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Bookings (${bookings.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Payments (${payments.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Enquiries (${sentInquiries.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (bookings.isEmpty()) {
                        item {
                            EmptyTripsPlaceholder("No bookings yet", "Explore Vacation stays or Outings to reserve your next trip.")
                        }
                    } else {
                        items(bookings, key = { it.id }) { booking ->
                            val prop = allProperties.firstOrNull { it.id == booking.propertyId }
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(booking.propertyTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                        StatusPill(booking.status)
                                    }
                                    Text(
                                        text = "${dateFmt.format(Date(booking.checkInEpoch * 1000L))} → ${dateFmt.format(Date(booking.checkOutEpoch * 1000L))} (${booking.nights} nights)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                    Text(
                                        text = "Total: ${BusinessEngine.formatMoney(booking.totalAmount, booking.currency)} • Payment: ${booking.paymentStatus}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = GoldAccent
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onOpenProperty(booking.propertyId) }) { Text("View Listing") }
                                        if (booking.paymentStatus == "pending" && booking.status !in listOf("cancelled", "refunded")) {
                                            Button(
                                                onClick = { onPayBooking(booking) },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg)
                                            ) { Text("Complete Payment") }
                                            TextButton(onClick = { onCancelBooking(booking) }) { Text("Cancel", color = WarningRed) }
                                        }
                                        if (booking.status in listOf("paid", "completed") && prop != null) {
                                            Button(
                                                onClick = { reviewBookingTarget = booking },
                                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg)
                                            ) { Text("Review") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (payments.isEmpty()) {
                        item { EmptyTripsPlaceholder("No payment records", "Your completed and pending checkout records will appear here.") }
                    } else {
                        items(payments, key = { it.id }) { pay ->
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(pay.paymentType.replace('_', ' ').uppercase(), color = GoldAccent, style = MaterialTheme.typography.labelMedium)
                                        StatusPill(pay.status)
                                    }
                                    Text(BusinessEngine.formatMoney(pay.amount, pay.currency), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    pay.propertyTitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = TextMuted) }
                                    Text("Ref: ${pay.transactionRef}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (sentInquiries.isEmpty()) {
                        item { EmptyTripsPlaceholder("No enquiries sent", "Tap Enquire on any property to message its owner or agent.") }
                    } else {
                        items(sentInquiries, key = { it.id }) { inq ->
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(inq.propertyTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        StatusPill(inq.inboxStatus)
                                    }
                                    Text(inq.message, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    if (!inq.ownerReply.isNullOrBlank()) {
                                        Surface(color = SurfaceElevated, shape = RoundedCornerShape(10.dp)) {
                                            Text(
                                                text = "Host Reply: ${inq.ownerReply}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MintAccent,
                                                modifier = Modifier.padding(10.dp)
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
    }

    val bookingForReview = reviewBookingTarget
    val propForReview = allProperties.firstOrNull { it.id == bookingForReview?.propertyId }
    if (bookingForReview != null && propForReview != null) {
        var rating by remember { mutableLongStateOf(5L) }
        var comment by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { reviewBookingTarget = null },
            containerColor = SurfaceDark,
            title = { Text("Review ${propForReview.title}", color = GoldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row {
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
                    OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Comment") }, minLines = 3)
                    if (error != null) Text(error!!, color = WarningRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            dismissButton = { TextButton(onClick = { reviewBookingTarget = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        if (comment.trim().length < 3) error = "Please enter at least 3 characters."
                        else onSubmitReview(propForReview, bookingForReview, rating, comment) {
                            reviewBookingTarget = null
                        }
                    }
                ) { Text("Submit") }
            }
        )
    }
}

@Composable
private fun EmptyTripsPlaceholder(title: String, subtitle: String) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(36.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
    }
}

@Composable
fun StatusPill(status: String) {
    val (bg, fg) = when (status.lowercase()) {
        "paid", "confirmed", "published", "completed", "approved", "active", "converted" ->
            EmeraldPrimary.copy(alpha = 0.16f) to MintAccent
        "failed", "cancelled", "refunded", "suspended", "removed", "lost" ->
            WarningRed.copy(alpha = 0.16f) to WarningRed
        else ->
            GoldAccent.copy(alpha = 0.16f) to GoldAccent
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = status.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    isAdminUser: Boolean,
    isBusy: Boolean,
    onSavePreferences: (name: String, phone: String?, role: String, country: String, language: String, currency: String) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember(userProfile?.userId, userProfile?.displayName) {
        mutableStateOf(userProfile?.displayName.orEmpty())
    }
    var phone by remember(userProfile?.userId, userProfile?.phone) {
        mutableStateOf(userProfile?.phone.orEmpty())
    }
    var role by remember(userProfile?.userId, userProfile?.role) {
        mutableStateOf(userProfile?.role ?: "customer")
    }
    var country by remember(userProfile?.userId, userProfile?.country) {
        mutableStateOf(userProfile?.country ?: "Kenya")
    }
    var language by remember(userProfile?.userId, userProfile?.preferredLanguage) {
        mutableStateOf(userProfile?.preferredLanguage ?: "English")
    }
    var currency by remember(userProfile?.userId, userProfile?.preferredCurrency) {
        mutableStateOf(userProfile?.preferredCurrency ?: "KSh")
    }
    var showCountryDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!userProfile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userProfile?.photoUrl,
                            contentDescription = "Profile avatar",
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(30.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(userProfile?.greetingName() ?: "Member", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text(userProfile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(userProfile?.role ?: "customer")
                            StatusPill("Plan: ${userProfile?.subscriptionPlanId ?: "free"}")
                        }
                    }
                }
            }
        }

        if (isAdminUser) {
            item {
                Button(
                    onClick = onOpenAdminDashboard,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_admin_dashboard_btn")
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open Admin Control Center", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenOwnerDashboard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Owner & Host Dashboard")
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceDark)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Account & Marketplace Preferences", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Account Role", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("customer", "owner", "agent").forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                OutlinedButton(onClick = { showCountryDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("${GlobalCatalog.flagForCountry(country)} Country: $country")
                }
                Text("Preferred Language", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlobalCatalog.languages.forEach { lang ->
                        FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang) })
                    }
                }
                Text("Preferred Currency", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlobalCatalog.currencies.take(6).forEach { cur ->
                        FilterChip(selected = currency == cur, onClick = { currency = cur }, label = { Text(cur) })
                    }
                }
                Button(
                    onClick = { onSavePreferences(displayName, phone, role, country, language, currency) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_profile_btn")
                ) {
                    Text("Save Preferences", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            HorizontalDivider(color = BorderSubtle)
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, WarningRed.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = WarningRed)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = WarningRed, fontWeight = FontWeight.SemiBold)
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
                showCountryDialog = false
            },
            onDismiss = { showCountryDialog = false }
        )
    }
}
