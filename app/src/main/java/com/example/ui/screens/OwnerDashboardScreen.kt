package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BusinessEngine
import com.example.data.model.AvailabilityBlock
import com.example.data.model.Booking
import com.example.data.model.Inquiry
import com.example.data.model.MonetizationSettings
import com.example.data.model.Payment
import com.example.data.model.Payout
import com.example.data.model.PromotionPlanInfo
import com.example.data.model.Property
import com.example.data.model.ReferralFee
import com.example.data.model.Review
import com.example.data.model.SubscriptionPlanInfo
import com.example.data.model.UserProfile
import com.example.ui.components.PromotionBadge
import com.example.ui.components.PropertyImage
import com.example.ui.components.SharePropertyDialog
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OwnerBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceSecondary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WarningRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val OWNER_TABS = listOf(
    "My Properties",
    "Add Property",
    "Bookings",
    "Inbox",
    "Calendar",
    "Leads",
    "Earnings",
    "Analytics",
    "Reviews",
    "Payments",
    "Subscription",
    "Settings"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OwnerDashboardScreen(
    userProfile: UserProfile?,
    ownerProperties: List<Property>,
    ownerBookings: List<Booking>,
    ownerInquiries: List<Inquiry>,
    ownerPayouts: List<Payout>,
    ownerPayments: List<Payment>,
    referralFees: List<ReferralFee>,
    selectedPropertyAvailability: List<AvailabilityBlock>,
    selectedPropertyReviews: List<Review>,
    monetizationSettings: MonetizationSettings,
    promotionPlans: List<PromotionPlanInfo>,
    initialTabIndex: Int = 0,
    onSelectProperty: (String) -> Unit,
    onViewProperty: (String) -> Unit,
    onAddProperty: () -> Unit,
    onEditProperty: (Property) -> Unit,
    onDeleteProperty: (String) -> Unit,
    onPromoteProperty: (Property, PromotionPlanInfo) -> Unit,
    onSubscribePlan: (SubscriptionPlanInfo) -> Unit,
    onUpdateBookingStatus: (Booking, String) -> Unit,
    onUpdateInquiry: (String, inboxStatus: String?, leadStatus: String?, reply: String?) -> Unit,
    onBlockDates: (Property, Long, Long, String) -> Unit,
    onUnblockDates: (String, String) -> Unit,
    onSaveSettings: (name: String, phone: String?, role: String, country: String, language: String, currency: String) -> Unit,
    onMessage: (String) -> Unit
) {
    var selectedTab by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, OWNER_TABS.lastIndex)) }
    var deleteConfirmProperty by remember { mutableStateOf<Property?>(null) }
    var promoteTargetProperty by remember { mutableStateOf<Property?>(null) }
    var shareTargetProperty by remember { mutableStateOf<Property?>(null) }
    var blockTargetProperty by remember { mutableStateOf<Property?>(null) }

    var activeCalendarPropId by remember(ownerProperties) {
        mutableStateOf(ownerProperties.firstOrNull()?.id.orEmpty())
    }
    LaunchedEffect(activeCalendarPropId) {
        if (activeCalendarPropId.isNotBlank()) {
            onSelectProperty(activeCalendarPropId)
        }
    }

    val totalViews = remember(ownerProperties) { ownerProperties.sumOf { it.viewsCount } }
    val totalEnquiries = remember(ownerProperties) { ownerProperties.sumOf { it.enquiriesCount } }
    val bookingRevenue = remember(ownerBookings) {
        ownerBookings.filter { it.paymentStatus == "paid" }.sumOf { it.totalAmount }
    }
    val totalEarnings = remember(ownerPayouts) {
        ownerPayouts.sumOf { it.amount }
    }
    val pendingPayments = remember(ownerBookings) {
        ownerBookings.filter { it.paymentStatus == "pending" && it.status != "cancelled" }.sumOf { it.totalAmount }
    }
    val cur = userProfile?.preferredCurrency ?: monetizationSettings.currency
    val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnerBg)
    ) {
        // Header & Dynamic Greeting
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceSecondary)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Welcome back, ${userProfile?.greetingName() ?: "Partner"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Owner & Host Studio • Plan: ${(userProfile?.subscriptionPlanId ?: "free").uppercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintAccent
                    )
                }
                Button(
                    onClick = onAddProperty,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
                    modifier = Modifier.testTag("owner_add_property_btn")
                ) {
                    Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }

            // 7 KPI Metrics Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val metrics = listOf(
                    "Properties" to "${ownerProperties.size}",
                    "Booking Revenue" to BusinessEngine.formatMoney(bookingRevenue, cur),
                    "Total Earnings" to BusinessEngine.formatMoney(totalEarnings, cur),
                    "Pending Payments" to BusinessEngine.formatMoney(pendingPayments, cur),
                    "Views" to "$totalViews",
                    "Enquiries" to "$totalEnquiries",
                    "Bookings" to "${ownerBookings.size}"
                )
                items(metrics) { (label, value) ->
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(value, style = MaterialTheme.typography.titleMedium, color = GoldAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = SurfaceSecondary,
            contentColor = MintAccent,
            edgePadding = 12.dp
        ) {
            OWNER_TABS.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = title,
                            color = if (selectedTab == idx) MintAccent else TextMuted
                        )
                    },
                    modifier = Modifier.testTag("owner_tab_${title.lowercase().replace(' ', '_')}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (ownerProperties.isEmpty()) {
                        item {
                            Surface(
                                color = SurfaceSecondary,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("No listings yet", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text("Publish your first property using the 8-step Global Estates wizard.", color = TextMuted)
                                    Button(
                                        onClick = onAddProperty,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg)
                                    ) { Text("Create First Listing") }
                                }
                            }
                        }
                    } else {
                        items(ownerProperties, key = { it.id }) { prop ->
                            val promoLabel = BusinessEngine.effectivePromotionLabel(prop)
                            Surface(
                                color = SurfaceSecondary,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        PropertyImage(
                                            imageRef = prop.coverImageUrl,
                                            contentDescription = prop.title,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(prop.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text("${prop.city}, ${prop.country} • ${prop.category}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                            Text(BusinessEngine.formatMoney(prop.price, prop.currency), color = GoldAccent, fontWeight = FontWeight.Bold)
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            StatusPill(prop.status)
                                            if (promoLabel != null) PromotionBadge(promoLabel)
                                        }
                                    }
                                    Text(
                                        text = "Views: ${prop.viewsCount} • Enquiries: ${prop.enquiriesCount} • Bookings: ${prop.bookingsCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { onViewProperty(prop.id) }) { Text("View") }
                                        OutlinedButton(onClick = { onEditProperty(prop) }) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit")
                                        }
                                        Button(
                                            onClick = { promoteTargetProperty = prop },
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg)
                                        ) { Text("Promote") }
                                        OutlinedButton(onClick = { blockTargetProperty = prop }) { Text("Block Dates") }
                                        OutlinedButton(
                                            onClick = {
                                                activeCalendarPropId = prop.id
                                                selectedTab = 4
                                            }
                                        ) { Text("Manage") }
                                        OutlinedButton(onClick = { shareTargetProperty = prop }) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share")
                                        }
                                        TextButton(onClick = { deleteConfirmProperty = prop }) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = WarningRed, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Delete", color = WarningRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Surface(
                            color = SurfaceSecondary,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Publish a New Estate", style = MaterialTheme.typography.headlineMedium, color = GoldAccent)
                                Text(
                                    text = "Launch the 8-step wizard with Photo Picker upload, GeoJSON parcel boundary mapping, and Gemini AI copywriter.",
                                    color = TextMuted
                                )
                                Button(
                                    onClick = onAddProperty,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Launch 8-Step Listing Wizard", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
                2 -> {
                    if (ownerBookings.isEmpty()) {
                        item { Text("No incoming bookings yet.", color = TextMuted) }
                    } else {
                        items(ownerBookings, key = { it.id }) { booking ->
                            Surface(
                                color = SurfaceSecondary,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(booking.propertyTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        StatusPill(booking.status)
                                    }
                                    Text("Guest: ${booking.guestName} (${booking.guestEmail})", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    Text(
                                        text = "${dateFmt.format(Date(booking.checkInEpoch * 1000L))} → ${dateFmt.format(Date(booking.checkOutEpoch * 1000L))} • ${booking.nights} night(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                    Text(
                                        text = "Gross: ${BusinessEngine.formatMoney(booking.totalAmount, booking.currency)} • Fee (${booking.commissionRate}%): ${BusinessEngine.formatMoney(booking.commissionAmount, booking.currency)} • Your Payout: ${BusinessEngine.formatMoney(booking.hostPayout, booking.currency)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MintAccent
                                    )
                                    if (booking.status !in listOf("cancelled", "refunded", "completed")) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (booking.status == "pending") {
                                                Button(
                                                    onClick = { onUpdateBookingStatus(booking, "confirmed") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg)
                                                ) { Text("Accept") }
                                                OutlinedButton(onClick = { onUpdateBookingStatus(booking, "cancelled") }) {
                                                    Text("Reject", color = WarningRed)
                                                }
                                            }
                                            if (booking.status in listOf("confirmed", "paid")) {
                                                Button(
                                                    onClick = { onUpdateBookingStatus(booking, "completed") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg)
                                                ) { Text("Mark Completed") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        var inboxFilter by remember { mutableStateOf("all") }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("all", "new", "read", "replied", "archived").forEach { f ->
                                FilterChip(selected = inboxFilter == f, onClick = { inboxFilter = f }, label = { Text(f.uppercase()) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        val visible = ownerInquiries.filter { inboxFilter == "all" || it.inboxStatus == inboxFilter }
                        if (visible.isEmpty()) {
                            Text("No enquiries in this folder.", color = TextMuted)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                visible.forEach { inq ->
                                    var replyText by remember(inq.id) { mutableStateOf(inq.ownerReply.orEmpty()) }
                                    Surface(
                                        color = SurfaceSecondary,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, BorderSubtle),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(inq.propertyTitle, style = MaterialTheme.typography.titleSmall, color = GoldAccent)
                                                StatusPill(inq.inboxStatus)
                                            }
                                            Text("From: ${inq.senderName} (${inq.senderEmail})", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                                            Text(inq.message, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                                            OutlinedTextField(
                                                value = replyText,
                                                onValueChange = { replyText = it },
                                                label = { Text("Reply to sender") },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = {
                                                        if (replyText.isNotBlank()) {
                                                            onUpdateInquiry(inq.id, "replied", null, replyText)
                                                        }
                                                    },
                                                    enabled = replyText.isNotBlank()
                                                ) { Text("Send Reply") }
                                                OutlinedButton(onClick = { onUpdateInquiry(inq.id, "read", null, null) }) { Text("Mark Read") }
                                                TextButton(onClick = { onUpdateInquiry(inq.id, "archived", null, null) }) { Text("Archive") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        Text("Availability Calendar Manager", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ownerProperties.forEach { prop ->
                                FilterChip(
                                    selected = activeCalendarPropId == prop.id,
                                    onClick = { activeCalendarPropId = prop.id },
                                    label = { Text(prop.title.take(22)) }
                                )
                            }
                        }
                    }
                    val selectedProp = ownerProperties.firstOrNull { it.id == activeCalendarPropId }
                    if (selectedProp != null) {
                        item {
                            Button(
                                onClick = { blockTargetProperty = selectedProp },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Block Dates on ${selectedProp.title}")
                            }
                        }
                        if (selectedPropertyAvailability.isEmpty()) {
                            item { Text("No blocked or booked dates for this property.", color = TextMuted) }
                        } else {
                            items(selectedPropertyAvailability, key = { it.id }) { blk ->
                                Surface(
                                    color = SurfaceSecondary,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "${dateFmt.format(Date(blk.startDateEpoch * 1000L))} → ${dateFmt.format(Date(blk.endDateEpoch * 1000L))}",
                                                color = TextPrimary,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text("${blk.reason} • ${blk.note.orEmpty()}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (blk.reason == "owner_blocked") {
                                            TextButton(onClick = { onUnblockDates(selectedProp.id, blk.id) }) {
                                                Text("Unblock", color = WarningRed)
                                            }
                                        } else {
                                            StatusPill("Reserved")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                5 -> {
                    if (ownerInquiries.isEmpty()) {
                        item { Text("No property leads recorded yet.", color = TextMuted) }
                    } else {
                        items(ownerInquiries, key = { it.id }) { lead ->
                            Surface(
                                color = SurfaceSecondary,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${lead.senderName} • ${lead.propertyTitle}", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                        StatusPill(lead.leadStatus)
                                    }
                                    Text("${lead.senderEmail} ${lead.senderPhone}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("new", "contacted", "qualified", "converted", "lost").forEach { stage ->
                                            FilterChip(
                                                selected = lead.leadStatus == stage,
                                                onClick = { onUpdateInquiry(lead.id, null, stage, null) },
                                                label = { Text(stage.uppercase()) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                6 -> {
                    item {
                        Text("Payout & Earnings Ledger", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                    }
                    if (ownerPayouts.isEmpty()) {
                        item { Text("No host payouts queued yet.", color = TextMuted) }
                    } else {
                        items(ownerPayouts, key = { it.id }) { payout ->
                            Surface(
                                color = SurfaceSecondary,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Booking #${payout.bookingId.take(8)}", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                        Text(BusinessEngine.formatMoney(payout.amount, payout.currency), color = MintAccent, fontWeight = FontWeight.Bold)
                                    }
                                    StatusPill(payout.status)
                                }
                            }
                        }
                    }
                }
                7 -> {
                    item {
                        var range by remember { mutableStateOf("30d") }
                        Text("Portfolio Performance Analytics", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("7d", "30d", "90d", "1y").forEach { r ->
                                FilterChip(selected = range == r, onClick = { range = r }, label = { Text(r.uppercase()) })
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val chartItems = listOf(
                            "Views" to totalViews.toFloat(),
                            "Enquiries" to totalEnquiries.toFloat(),
                            "Bookings" to ownerBookings.size.toFloat(),
                            "Favorites" to ownerProperties.sumOf { it.favoritesCount }.toFloat()
                        )
                        val maxVal = chartItems.maxOf { it.second }.coerceAtLeast(1f)
                        Surface(
                            color = SurfaceSecondary,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Engagement Funnel ($range)", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                ) {
                                    val barWidth = size.width / (chartItems.size * 2f)
                                    chartItems.forEachIndexed { i, (_, value) ->
                                        val h = (value / maxVal) * (size.height - 20f)
                                        val x = barWidth * (i * 2 + 0.5f)
                                        drawRect(
                                            color = if (i % 2 == 0) EmeraldPrimary else GoldAccent,
                                            topLeft = Offset(x, size.height - h),
                                            size = Size(barWidth, h.coerceAtLeast(4f))
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                    chartItems.forEach { (lbl, v) ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("${v.toInt()}", color = GoldAccent, fontWeight = FontWeight.Bold)
                                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                8 -> {
                    item {
                        Text("Property Reviews", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ownerProperties.forEach { prop ->
                                FilterChip(
                                    selected = activeCalendarPropId == prop.id,
                                    onClick = { activeCalendarPropId = prop.id },
                                    label = { Text(prop.title.take(22)) }
                                )
                            }
                        }
                    }
                    if (selectedPropertyReviews.isEmpty()) {
                        item { Text("No guest reviews for the selected property yet.", color = TextMuted) }
                    } else {
                        items(selectedPropertyReviews, key = { it.id }) { rev ->
                            Surface(
                                color = SurfaceSecondary,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(rev.reviewerName, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                        Text("${"★".repeat(rev.rating.toInt())}", color = GoldAccent)
                                    }
                                    Text(rev.comment, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                9 -> {
                    if (ownerPayments.isEmpty()) {
                        item { Text("No owner payment transactions yet.", color = TextMuted) }
                    } else {
                        items(ownerPayments, key = { it.id }) { pay ->
                            Surface(
                                color = SurfaceSecondary,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(pay.paymentType.replace('_', ' ').uppercase(), color = GoldAccent, style = MaterialTheme.typography.labelMedium)
                                        Text(BusinessEngine.formatMoney(pay.amount, pay.currency), color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                        Text("Ref: ${pay.transactionRef}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                    StatusPill(pay.status)
                                }
                            }
                        }
                    }
                }
                10 -> {
                    val plans = BusinessEngine.subscriptionPlansFromSettings(monetizationSettings)
                    items(plans, key = { it.id }) { plan ->
                        val isCurrent = (userProfile?.subscriptionPlanId ?: "free") == plan.id
                        Surface(
                            color = SurfaceSecondary,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, if (isCurrent) EmeraldPrimary else BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(plan.name, style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                                    Text(
                                        text = if (plan.price <= 0.0) "FREE" else "${BusinessEngine.formatMoney(plan.price, plan.currency)} / mo",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                plan.features.forEach { feat ->
                                    Text("• $feat", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = { onSubscribePlan(plan) },
                                    enabled = !isCurrent && plan.price > 0.0,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("subscribe_plan_${plan.id}")
                                ) {
                                    Text(if (isCurrent) "Current Plan" else if (plan.price <= 0.0) "Included" else "Upgrade to ${plan.name}")
                                }
                            }
                        }
                    }
                }
                else -> {
                    item {
                        var name by remember(userProfile) { mutableStateOf(userProfile?.displayName.orEmpty()) }
                        var role by remember(userProfile) { mutableStateOf(userProfile?.role ?: "owner") }
                        var currency by remember(userProfile) { mutableStateOf(userProfile?.preferredCurrency ?: "KSh") }
                        Surface(
                            color = SurfaceSecondary,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Host Profile & Preferences", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Host Display Name") }, modifier = Modifier.fillMaxWidth())
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("customer", "owner", "agent").forEach { r ->
                                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.uppercase()) })
                                    }
                                }
                                OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("Preferred Currency") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onSaveSettings(
                                            name,
                                            userProfile?.phone,
                                            role,
                                            userProfile?.country ?: "Kenya",
                                            userProfile?.preferredLanguage ?: "English",
                                            currency
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Save Host Settings") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (deleteConfirmProperty != null) {
        val target = deleteConfirmProperty!!
        AlertDialog(
            onDismissRequest = { deleteConfirmProperty = null },
            containerColor = SurfaceDark,
            title = { Text("Delete Listing?", color = WarningRed) },
            text = { Text("Remove \"${target.title}\" from the marketplace?", color = TextPrimary) },
            dismissButton = { TextButton(onClick = { deleteConfirmProperty = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProperty(target.id)
                        deleteConfirmProperty = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningRed, contentColor = TextPrimary)
                ) { Text("Delete") }
            }
        )
    }

    if (promoteTargetProperty != null) {
        val target = promoteTargetProperty!!
        AlertDialog(
            onDismissRequest = { promoteTargetProperty = null },
            containerColor = SurfaceDark,
            title = { Text("Promote ${target.title}", color = GoldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    promotionPlans.filter { it.active }.forEach { plan ->
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    promoteTargetProperty = null
                                    onPromoteProperty(target, plan)
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(plan.name, style = MaterialTheme.typography.titleSmall, color = GoldAccent)
                                    Text(BusinessEngine.formatMoney(plan.price, plan.currency), color = MintAccent, fontWeight = FontWeight.Bold)
                                }
                                Text("${plan.days} days • ${plan.benefits.firstOrNull().orEmpty()}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { promoteTargetProperty = null }) { Text("Close") } }
        )
    }

    if (blockTargetProperty != null) {
        val target = blockTargetProperty!!
        val startDefault = remember { (System.currentTimeMillis() / 86_400_000L) * 86_400L + 86_400L }
        var startSec by remember { mutableLongStateOf(startDefault) }
        var endSec by remember { mutableLongStateOf(startDefault + 2 * 86_400L) }
        var note by remember { mutableStateOf("Owner maintenance") }
        var pickStart by remember { mutableStateOf(false) }
        var pickEnd by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { blockTargetProperty = null },
            containerColor = SurfaceDark,
            title = { Text("Block Availability Dates", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickStart = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Start: ${dateFmt.format(Date(startSec * 1000L))}")
                    }
                    OutlinedButton(onClick = { pickEnd = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("End: ${dateFmt.format(Date(endSec * 1000L))}")
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true)
                }
            },
            dismissButton = { TextButton(onClick = { blockTargetProperty = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onBlockDates(target, startSec, endSec.coerceAtLeast(startSec), note)
                        blockTargetProperty = null
                    }
                ) { Text("Block Range") }
            }
        )

        if (pickStart) {
            val st = rememberDatePickerState(initialSelectedDateMillis = startSec * 1000L)
            DatePickerDialog(
                onDismissRequest = { pickStart = false },
                confirmButton = {
                    TextButton(onClick = {
                        st.selectedDateMillis?.let { startSec = (it / 86_400_000L) * 86_400L }
                        if (endSec < startSec) endSec = startSec
                        pickStart = false
                    }) { Text("OK") }
                }
            ) { DatePicker(state = st) }
        }
        if (pickEnd) {
            val st = rememberDatePickerState(initialSelectedDateMillis = endSec * 1000L)
            DatePickerDialog(
                onDismissRequest = { pickEnd = false },
                confirmButton = {
                    TextButton(onClick = {
                        st.selectedDateMillis?.let { endSec = (it / 86_400_000L) * 86_400L }
                        pickEnd = false
                    }) { Text("OK") }
                }
            ) { DatePicker(state = st) }
        }
    }

    if (shareTargetProperty != null) {
        SharePropertyDialog(
            property = shareTargetProperty!!,
            onMessage = onMessage,
            onDismiss = { shareTargetProperty = null }
        )
    }
}
