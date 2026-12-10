package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BusinessEngine
import com.example.data.model.Booking
import com.example.data.model.MonetizationSettings
import com.example.data.model.Payment
import com.example.data.model.Property
import com.example.data.model.ReferralFee
import com.example.data.model.Review
import com.example.data.model.UserProfile
import com.example.ui.components.PromotionBadge
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceSecondary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WarningRed
import java.util.Calendar

private val ADMIN_TABS = listOf(
    "Overview",
    "Properties",
    "Users",
    "Payments",
    "Settings",
    "Referrals",
    "Reviews"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    isAdminUser: Boolean,
    allProperties: List<Property>,
    allUsers: List<UserProfile>,
    allPayments: List<Payment>,
    allBookings: List<Booking>,
    referralFees: List<ReferralFee>,
    selectedPropertyReviews: List<Review>,
    settings: MonetizationSettings,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSelectPropertyForReviews: (String) -> Unit,
    onUpdatePropertyAdmin: (propertyId: String, status: String?, promoPlan: String?, promoStatus: String?, promoDays: Long?) -> Unit,
    onSoftDeleteProperty: (String) -> Unit,
    onChangeUserRole: (userId: String, role: String) -> Unit,
    onRefundPayment: (Payment, String) -> Unit,
    onSaveSettings: (MonetizationSettings) -> Unit,
    onSaveReferralFee: (ReferralFee) -> Unit,
    onModerateReview: (propertyId: String, reviewId: String, status: String) -> Unit
) {
    if (!isAdminUser) {
        Scaffold(
            containerColor = ObsidianBg,
            topBar = {
                TopAppBar(
                    title = { Text("Restricted Access", color = TextPrimary) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = WarningRed)
                Spacer(Modifier.height(10.dp))
                Text("Admin privileges required", style = MaterialTheme.typography.headlineMedium, color = WarningRed)
                Text("Only verified Global Estates administrators may access this panel.", color = TextMuted)
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var propSearch by remember { mutableStateOf("") }
    var payFilter by remember { mutableStateOf("all") }
    var refundTarget by remember { mutableStateOf<Payment?>(null) }
    var featurePropTarget by remember { mutableStateOf<Property?>(null) }
    var showNewReferralDialog by remember { mutableStateOf(false) }

    var reviewPropId by remember(allProperties) {
        mutableStateOf(allProperties.firstOrNull { it.status != "deleted" }?.id.orEmpty())
    }
    LaunchedEffect(reviewPropId, selectedTab) {
        if (selectedTab == 6 && reviewPropId.isNotBlank()) {
            onSelectPropertyForReviews(reviewPropId)
        }
    }

    // Revenue aggregations from live Firestore collections
    val paidPayments = remember(allPayments) { allPayments.filter { it.status == "paid" } }
    val promoRevenue = remember(paidPayments) { paidPayments.filter { it.paymentType == "listing_promotion" }.sumOf { it.amount } }
    val subRevenue = remember(paidPayments) { paidPayments.filter { it.paymentType == "subscription" }.sumOf { it.amount } }
    val bookingCommission = remember(allBookings) {
        allBookings.filter { it.paymentStatus == "paid" }.sumOf { it.commissionAmount }
    }
    val referralRevenue = remember(referralFees) {
        referralFees.filter { it.status == "paid" }.sumOf { it.amount }
    }
    val totalPlatformRevenue = promoRevenue + subRevenue + bookingCommission + referralRevenue

    val startOfTodayMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val startOfMonthMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayRevenue = remember(paidPayments) {
        paidPayments.filter { (it.createdAt?.toDate()?.time ?: 0L) >= startOfTodayMs }.sumOf { it.platformFee }
    }
    val monthRevenue = remember(paidPayments) {
        paidPayments.filter { (it.createdAt?.toDate()?.time ?: 0L) >= startOfMonthMs }.sumOf { it.platformFee }
    }

    val cur = settings.currency

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Admin Control Center", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                        Text("Monetization, Listings, Users & Moderation", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = SurfaceDark,
                contentColor = GoldAccent,
                edgePadding = 12.dp
            ) {
                ADMIN_TABS.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, color = if (selectedTab == idx) GoldAccent else TextMuted) },
                        modifier = Modifier.testTag("admin_tab_${title.lowercase()}")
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
                        val activeSubs = allUsers.count { it.subscriptionPlanId != "free" && it.subscriptionStatus == "active" }
                        val featuredCount = allProperties.count { BusinessEngine.effectivePromotionRank(it) > 0 }
                        val kpis = listOf(
                            "Total Platform Revenue" to BusinessEngine.formatMoney(totalPlatformRevenue, cur),
                            "Today's Fees" to BusinessEngine.formatMoney(todayRevenue, cur),
                            "This Month's Fees" to BusinessEngine.formatMoney(monthRevenue, cur),
                            "Featured Promo Revenue" to BusinessEngine.formatMoney(promoRevenue, cur),
                            "Subscription Revenue" to BusinessEngine.formatMoney(subRevenue, cur),
                            "Booking Commission" to BusinessEngine.formatMoney(bookingCommission, cur),
                            "Referral Revenue (Paid)" to BusinessEngine.formatMoney(referralRevenue, cur),
                            "Payments (Paid / Fail / Pend)" to "${paidPayments.size} / ${allPayments.count { it.status == "failed" }} / ${allPayments.count { it.status == "pending" }}",
                            "Users (Cust / Own / Agt)" to "${allUsers.count { it.role == "customer" }} / ${allUsers.count { it.role == "owner" }} / ${allUsers.count { it.role == "agent" }}",
                            "Active Subscriptions" to "$activeSubs",
                            "Total Bookings" to "${allBookings.size}",
                            "Active Featured Listings" to "$featuredCount"
                        )
                        items(kpis) { (label, value) ->
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                                    Text(value, color = GoldAccent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            OutlinedTextField(
                                value = propSearch,
                                onValueChange = { propSearch = it },
                                label = { Text("Filter properties by title or city") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        val filtered = allProperties.filter { p ->
                            p.status != "deleted" && (propSearch.isBlank() ||
                                p.title.contains(propSearch, ignoreCase = true) ||
                                p.city.contains(propSearch, ignoreCase = true))
                        }
                        items(filtered, key = { it.id }) { prop ->
                            val promoLabel = BusinessEngine.effectivePromotionLabel(prop)
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prop.title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                            Text("${prop.city}, ${prop.country} • Owner: ${prop.hostName}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            StatusPill(prop.status)
                                            if (promoLabel != null) PromotionBadge(promoLabel)
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { featurePropTarget = prop },
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg)
                                        ) { Text("Feature") }
                                        if (promoLabel != null) {
                                            OutlinedButton(onClick = { onUpdatePropertyAdmin(prop.id, null, "none", "none", null) }) {
                                                Text("Remove Promo")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val next = if (prop.status == "published") "suspended" else "published"
                                                onUpdatePropertyAdmin(prop.id, next, null, null, null)
                                            }
                                        ) {
                                            Text(if (prop.status == "published") "Suspend" else "Publish")
                                        }
                                        TextButton(onClick = { onSoftDeleteProperty(prop.id) }) {
                                            Text("Delete", color = WarningRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        items(allUsers, key = { it.userId }) { u ->
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(u.greetingName(), color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                            Text("${u.email} • Plan: ${u.subscriptionPlanId}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPill(u.role)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("customer", "owner", "agent").forEach { r ->
                                            FilterChip(
                                                selected = u.role == r,
                                                onClick = { onChangeUserRole(u.userId, r) },
                                                label = { Text(r.uppercase()) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        item {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("all", "paid", "failed", "pending", "refunded").forEach { st ->
                                    FilterChip(selected = payFilter == st, onClick = { payFilter = st }, label = { Text(st.uppercase()) })
                                }
                            }
                        }
                        val list = allPayments.filter { payFilter == "all" || it.status == payFilter }
                        items(list, key = { it.id }) { pay ->
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${pay.paymentType.uppercase()} • ${BusinessEngine.formatMoney(pay.amount, pay.currency)}", color = GoldAccent, style = MaterialTheme.typography.titleSmall)
                                        StatusPill(pay.status)
                                    }
                                    Text("Ref: ${pay.transactionRef} • User: ${pay.userId.take(8)}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                    if (!pay.refundReason.isNullOrBlank()) {
                                        Text("Refund Note: ${pay.refundReason}", color = WarningRed, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (pay.status == "paid") {
                                        OutlinedButton(onClick = { refundTarget = pay }) {
                                            Text("Issue Refund", color = WarningRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    4 -> {
                        item {
                            AdminMonetizationSettingsCard(
                                settings = settings,
                                isBusy = isBusy,
                                onSave = onSaveSettings
                            )
                        }
                    }
                    5 -> {
                        item {
                            Button(
                                onClick = { showNewReferralDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Record New Referral Fee", fontWeight = FontWeight.Bold) }
                        }
                        if (referralFees.isEmpty()) {
                            item { Text("No referral fee records yet.", color = TextMuted) }
                        } else {
                            items(referralFees, key = { it.id }) { ref ->
                                Surface(
                                    color = SurfaceDark,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${ref.propertyTitle} (${ref.customerName})", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                            StatusPill(ref.status)
                                        }
                                        Text("Owner: ${ref.ownerName} • ${BusinessEngine.formatMoney(ref.amount, ref.currency)}", color = GoldAccent)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("confirmed", "paid", "cancelled").forEach { st ->
                                                OutlinedButton(onClick = { onSaveReferralFee(ref.copy(status = st)) }) {
                                                    Text(st.replaceFirstChar { it.uppercase() })
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            Text("Select Property to Moderate Reviews", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                allProperties.filter { it.status != "deleted" }.forEach { p ->
                                    FilterChip(selected = reviewPropId == p.id, onClick = { reviewPropId = p.id }, label = { Text(p.title.take(20)) })
                                }
                            }
                        }
                        if (selectedPropertyReviews.isEmpty()) {
                            item { Text("No reviews on this property.", color = TextMuted) }
                        } else {
                            items(selectedPropertyReviews, key = { it.id }) { rev ->
                                Surface(
                                    color = SurfaceDark,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${rev.reviewerName} (${rev.rating}★)", color = TextPrimary)
                                            StatusPill(rev.moderationStatus)
                                        }
                                        Text(rev.comment, color = TextMuted)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { onModerateReview(rev.propertyId, rev.id, "approved") }) { Text("Approve") }
                                            OutlinedButton(onClick = { onModerateReview(rev.propertyId, rev.id, "flagged") }) { Text("Flag") }
                                            TextButton(onClick = { onModerateReview(rev.propertyId, rev.id, "removed") }) { Text("Remove", color = WarningRed) }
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

    if (featurePropTarget != null) {
        val target = featurePropTarget!!
        AlertDialog(
            onDismissRequest = { featurePropTarget = null },
            containerColor = SurfaceDark,
            title = { Text("Feature ${target.title}", color = GoldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple("featured", "Featured", settings.featuredDays),
                        Triple("premium", "Premium", settings.premiumDays),
                        Triple("top_placement", "Top Placement", settings.topPlacementDays)
                    ).forEach { (id, label, days) ->
                        Button(
                            onClick = {
                                onUpdatePropertyAdmin(target.id, null, id, "active", days)
                                featurePropTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("$label ($days days)") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { featurePropTarget = null }) { Text("Cancel") } }
        )
    }

    if (refundTarget != null) {
        val target = refundTarget!!
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { refundTarget = null },
            containerColor = SurfaceDark,
            title = { Text("Refund Payment ${target.transactionRef}", color = WarningRed) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Amount: ${BusinessEngine.formatMoney(target.amount, target.currency)}", color = TextPrimary)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Refund Reason *") })
                }
            },
            dismissButton = { TextButton(onClick = { refundTarget = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        if (reason.isNotBlank()) {
                            onRefundPayment(target, reason)
                            refundTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningRed, contentColor = TextPrimary)
                ) { Text("Confirm Refund") }
            }
        )
    }

    if (showNewReferralDialog) {
        val firstProp = allProperties.firstOrNull { it.status != "deleted" }
        var propTitle by remember { mutableStateOf(firstProp?.title.orEmpty()) }
        var ownerName by remember { mutableStateOf(firstProp?.hostName.orEmpty()) }
        var customerName by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("5000") }

        AlertDialog(
            onDismissRequest = { showNewReferralDialog = false },
            containerColor = SurfaceDark,
            title = { Text("New Lead / Referral Fee", color = GoldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = propTitle, onValueChange = { propTitle = it }, label = { Text("Property Title") })
                    OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Owner / Agent Name") })
                    OutlinedTextField(value = customerName, onValueChange = { customerName = it }, label = { Text("Customer / Buyer Name") })
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it.filter(Char::isDigit) }, label = { Text("Fee Amount ($cur)") })
                }
            },
            dismissButton = { TextButton(onClick = { showNewReferralDialog = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        if (propTitle.isNotBlank() && customerName.isNotBlank()) {
                            onSaveReferralFee(
                                ReferralFee(
                                    leadId = "lead_${System.currentTimeMillis()}",
                                    propertyId = firstProp?.id ?: "manual",
                                    propertyTitle = propTitle,
                                    ownerId = firstProp?.ownerId ?: "admin",
                                    ownerName = ownerName.ifBlank { "Partner" },
                                    customerName = customerName,
                                    amount = amountStr.toDoubleOrNull() ?: 0.0,
                                    currency = cur,
                                    status = "pending"
                                )
                            )
                            showNewReferralDialog = false
                        }
                    }
                ) { Text("Create") }
            }
        )
    }
}

@Composable
private fun AdminMonetizationSettingsCard(
    settings: MonetizationSettings,
    isBusy: Boolean,
    onSave: (MonetizationSettings) -> Unit
) {
    var commissionStr by remember(settings) { mutableStateOf(settings.commissionPercent.toString()) }
    var featuredPrice by remember(settings) { mutableStateOf(settings.featuredPrice.toLong().toString()) }
    var featuredDays by remember(settings) { mutableStateOf(settings.featuredDays.toString()) }
    var featuredActive by remember(settings) { mutableStateOf(settings.featuredActive) }
    var premiumPrice by remember(settings) { mutableStateOf(settings.premiumPrice.toLong().toString()) }
    var premiumDays by remember(settings) { mutableStateOf(settings.premiumDays.toString()) }
    var premiumActive by remember(settings) { mutableStateOf(settings.premiumActive) }
    var topPrice by remember(settings) { mutableStateOf(settings.topPlacementPrice.toLong().toString()) }
    var topDays by remember(settings) { mutableStateOf(settings.topPlacementDays.toString()) }
    var topActive by remember(settings) { mutableStateOf(settings.topPlacementActive) }

    var basicPrice by remember(settings) { mutableStateOf(settings.basicPrice.toLong().toString()) }
    var basicLimit by remember(settings) { mutableStateOf(settings.basicListingLimit.toString()) }
    var proPrice by remember(settings) { mutableStateOf(settings.proPrice.toLong().toString()) }
    var proLimit by remember(settings) { mutableStateOf(settings.proListingLimit.toString()) }
    var agencyPrice by remember(settings) { mutableStateOf(settings.agencyPrice.toLong().toString()) }
    var agencyLimit by remember(settings) { mutableStateOf(settings.agencyListingLimit.toString()) }

    Surface(
        color = SurfaceSecondary,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Platform Monetization Controls", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
            OutlinedTextField(
                value = commissionStr,
                onValueChange = { commissionStr = it },
                label = { Text("Booking Commission % (Vacation & Outings)") },
                modifier = Modifier.fillMaxWidth()
            )
            Text("Promoted Tiers", style = MaterialTheme.typography.titleSmall, color = MintAccent)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = featuredPrice, onValueChange = { featuredPrice = it.filter(Char::isDigit) }, label = { Text("Featured Price") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = featuredDays, onValueChange = { featuredDays = it.filter(Char::isDigit) }, label = { Text("Days") }, modifier = Modifier.weight(0.7f))
                Switch(checked = featuredActive, onCheckedChange = { featuredActive = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = premiumPrice, onValueChange = { premiumPrice = it.filter(Char::isDigit) }, label = { Text("Premium Price") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = premiumDays, onValueChange = { premiumDays = it.filter(Char::isDigit) }, label = { Text("Days") }, modifier = Modifier.weight(0.7f))
                Switch(checked = premiumActive, onCheckedChange = { premiumActive = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = topPrice, onValueChange = { topPrice = it.filter(Char::isDigit) }, label = { Text("Top Tier Price") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = topDays, onValueChange = { topDays = it.filter(Char::isDigit) }, label = { Text("Days") }, modifier = Modifier.weight(0.7f))
                Switch(checked = topActive, onCheckedChange = { topActive = it })
            }
            Text("Subscription Plans", style = MaterialTheme.typography.titleSmall, color = MintAccent)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = basicPrice, onValueChange = { basicPrice = it.filter(Char::isDigit) }, label = { Text("Basic Price") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = basicLimit, onValueChange = { basicLimit = it.filter(Char::isDigit) }, label = { Text("Listings") }, modifier = Modifier.weight(0.8f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = proPrice, onValueChange = { proPrice = it.filter(Char::isDigit) }, label = { Text("Pro Price") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = proLimit, onValueChange = { proLimit = it.filter(Char::isDigit) }, label = { Text("Listings") }, modifier = Modifier.weight(0.8f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = agencyPrice, onValueChange = { agencyPrice = it.filter(Char::isDigit) }, label = { Text("Agency Price") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = agencyLimit, onValueChange = { agencyLimit = it.filter(Char::isDigit) }, label = { Text("Listings") }, modifier = Modifier.weight(0.8f))
            }
            Button(
                onClick = {
                    onSave(
                        settings.copy(
                            commissionPercent = (commissionStr.toDoubleOrNull() ?: settings.commissionPercent).coerceIn(0.0, 50.0),
                            featuredPrice = featuredPrice.toDoubleOrNull() ?: settings.featuredPrice,
                            featuredDays = (featuredDays.toLongOrNull() ?: settings.featuredDays).coerceIn(1L, 365L),
                            featuredActive = featuredActive,
                            premiumPrice = premiumPrice.toDoubleOrNull() ?: settings.premiumPrice,
                            premiumDays = (premiumDays.toLongOrNull() ?: settings.premiumDays).coerceIn(1L, 365L),
                            premiumActive = premiumActive,
                            topPlacementPrice = topPrice.toDoubleOrNull() ?: settings.topPlacementPrice,
                            topPlacementDays = (topDays.toLongOrNull() ?: settings.topPlacementDays).coerceIn(1L, 365L),
                            topPlacementActive = topActive,
                            basicPrice = basicPrice.toDoubleOrNull() ?: settings.basicPrice,
                            basicListingLimit = basicLimit.toLongOrNull() ?: settings.basicListingLimit,
                            proPrice = proPrice.toDoubleOrNull() ?: settings.proPrice,
                            proListingLimit = proLimit.toLongOrNull() ?: settings.proListingLimit,
                            agencyPrice = agencyPrice.toDoubleOrNull() ?: settings.agencyPrice,
                            agencyListingLimit = agencyLimit.toLongOrNull() ?: settings.agencyListingLimit
                        )
                    )
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_settings_btn")
            ) { Text("Save Global Monetization Settings", fontWeight = FontWeight.Bold) }
        }
    }
}
