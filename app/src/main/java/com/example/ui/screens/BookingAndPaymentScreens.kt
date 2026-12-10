package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.core.BusinessEngine
import com.example.data.model.AvailabilityBlock
import com.example.data.model.MonetizationSettings
import com.example.data.model.Payment
import com.example.data.model.Property
import com.example.data.repository.CheckoutInitResult
import com.example.ui.components.PropertyImage
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InfoBlue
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingFlowScreen(
    property: Property,
    availabilityBlocks: List<AvailabilityBlock>,
    settings: MonetizationSettings,
    isBusy: Boolean,
    onBack: () -> Unit,
    onConfirmBooking: (checkInEpochSec: Long, checkOutEpochSec: Long, guestsCount: Long) -> Unit
) {
    val todayDayEpoch = remember { (System.currentTimeMillis() / 86_400_000L) * 86_400L + 86_400L }
    var checkInEpochSec by remember { mutableLongStateOf(todayDayEpoch) }
    var checkOutEpochSec by remember { mutableLongStateOf(todayDayEpoch + 2 * 86_400L) }
    var guestsCount by remember { mutableLongStateOf(1L.coerceAtMost(property.guests.coerceAtLeast(1L))) }
    var showCheckInPicker by remember { mutableStateOf(false) }
    var showCheckOutPicker by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("EEE, MMM dd, yyyy", Locale.US) }
    val nights = ((checkOutEpochSec - checkInEpochSec) / 86_400L).coerceAtLeast(1L)
    val hasOverlap = remember(checkInEpochSec, checkOutEpochSec, availabilityBlocks) {
        BusinessEngine.hasDateOverlap(checkInEpochSec, checkOutEpochSec, availabilityBlocks)
    }
    val breakdown = remember(property.price, nights, property.category, settings.commissionPercent) {
        BusinessEngine.calculateBookingBreakdown(
            nightlyPrice = property.price,
            nights = nights,
            category = property.category,
            commissionPercent = settings.commissionPercent
        )
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = { Text("Confirm Reservation", color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PropertyImage(
                        imageRef = property.coverImageUrl,
                        contentDescription = property.title,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(property.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${property.location}, ${property.country}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Text(
                            text = "${BusinessEngine.formatMoney(property.price, property.currency)} / night",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldAccent
                        )
                    }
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
                    Text("Dates & Guests", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showCheckInPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("booking_checkin_btn")
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text("Check-in", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(dateFmt.format(Date(checkInEpochSec * 1000L)), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        OutlinedButton(
                            onClick = { showCheckOutPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("booking_checkout_btn")
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text("Check-out", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(dateFmt.format(Date(checkOutEpochSec * 1000L)), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Guests", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Max ${property.guests.coerceAtLeast(1)} allowed", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { if (guestsCount > 1) guestsCount -= 1 },
                                enabled = guestsCount > 1
                            ) { Text("-") }
                            Text("$guestsCount", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            OutlinedButton(
                                onClick = { if (guestsCount < property.guests.coerceAtLeast(1)) guestsCount += 1 },
                                enabled = guestsCount < property.guests.coerceAtLeast(1)
                            ) { Text("+") }
                        }
                    }
                }
            }

            if (hasOverlap) {
                item {
                    Surface(
                        color = WarningRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, WarningRed.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = WarningRed)
                            Text(
                                text = if (checkOutEpochSec <= checkInEpochSec) {
                                    "Check-out date must be after check-in date."
                                } else {
                                    "These dates overlap an existing booking or blocked period. Choose different dates."
                                },
                                color = WarningRed,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Price Breakdown", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                    SummaryLine(
                        label = "${BusinessEngine.formatMoney(property.price, property.currency)} × $nights night(s)",
                        value = BusinessEngine.formatMoney(breakdown.baseAmount, property.currency)
                    )
                    if (breakdown.commissionAmount > 0.0) {
                        SummaryLine(
                            label = "Includes ${breakdown.commissionPercent}% platform fee",
                            value = BusinessEngine.formatMoney(breakdown.commissionAmount, property.currency),
                            muted = true
                        )
                    }
                    HorizontalDivider(color = BorderSubtle)
                    SummaryLine(
                        label = "Total Due",
                        value = BusinessEngine.formatMoney(breakdown.totalAmount, property.currency),
                        highlight = true
                    )
                }
            }

            item {
                Button(
                    onClick = { onConfirmBooking(checkInEpochSec, checkOutEpochSec, guestsCount) },
                    enabled = !hasOverlap && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("confirm_booking_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ObsidianBg)
                    } else {
                        Text("Continue to Payment", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showCheckInPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = checkInEpochSec * 1000L)
        DatePickerDialog(
            onDismissRequest = { showCheckInPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { ms ->
                            val newStart = (ms / 86_400_000L) * 86_400L
                            checkInEpochSec = newStart
                            if (checkOutEpochSec <= newStart) {
                                checkOutEpochSec = newStart + 86_400L
                            }
                        }
                        showCheckInPicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showCheckInPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (showCheckOutPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = checkOutEpochSec * 1000L)
        DatePickerDialog(
            onDismissRequest = { showCheckOutPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { ms ->
                            checkOutEpochSec = (ms / 86_400_000L) * 86_400L
                        }
                        showCheckOutPicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showCheckOutPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, muted: Boolean = false, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (muted) TextMuted else TextPrimary
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (highlight) GoldAccent else if (muted) TextMuted else TextPrimary,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    checkout: CheckoutInitResult,
    isBusy: Boolean,
    onCompleteSandboxPayment: () -> Unit,
    onSimulateFailure: () -> Unit,
    onCancelPayment: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val typeLabel = when (checkout.paymentType) {
        "booking" -> "Booking Reservation"
        "listing_promotion" -> "Listing Promotion (${checkout.planId?.replace('_', ' ') ?: "Featured"})"
        "subscription" -> "Owner Subscription (${checkout.planId?.uppercase() ?: "Plan"})"
        else -> checkout.paymentType
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = { Text("Global Estates Checkout", color = TextPrimary) },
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = GoldAccent)
                        Text(typeLabel, style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                    }
                    Text(
                        text = BusinessEngine.formatMoney(checkout.amount, checkout.currency),
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary
                    )
                    Text("Session: ${checkout.sessionId}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }

            Surface(
                color = if (checkout.isLiveStripeConfigured) EmeraldPrimary.copy(alpha = 0.14f) else InfoBlue.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (checkout.isLiveStripeConfigured) EmeraldPrimary.copy(alpha = 0.5f) else InfoBlue.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (checkout.isLiveStripeConfigured) MintAccent else InfoBlue
                    )
                    Text(
                        text = if (checkout.isLiveStripeConfigured) {
                            "Live Stripe Checkout session initialized. Complete payment in browser or confirm sandbox test."
                        } else {
                            "Sandbox Test Checkout Mode active (configure STRIPE_BACKEND_URL & STRIPE_PUBLISHABLE_KEY in Secrets/.env for live Stripe card processing)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            if (checkout.isLiveStripeConfigured && !checkout.checkoutUrl.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(checkout.checkoutUrl))
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open Stripe Checkout Page")
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = onCompleteSandboxPayment,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("complete_sandbox_payment_btn")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ObsidianBg)
                } else {
                    Text("Complete Sandbox Payment", fontWeight = FontWeight.Bold)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSimulateFailure,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fail_payment_btn")
                ) { Text("Simulate Decline", color = WarningRed) }
                OutlinedButton(
                    onClick = onCancelPayment,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cancel_payment_btn")
                ) { Text("Cancel") }
            }
        }
    }
}

@Composable
fun PaymentSuccessScreen(
    payment: Payment?,
    onGoToDashboard: () -> Unit,
    onViewProperty: (String) -> Unit,
    onViewTrips: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(EmeraldPrimary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = "Payment Confirmed", tint = MintAccent, modifier = Modifier.size(52.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("Payment Confirmed", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        if (payment != null) {
            Text(
                text = BusinessEngine.formatMoney(payment.amount, payment.currency),
                style = MaterialTheme.typography.headlineLarge,
                color = GoldAccent
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Reference: ${payment.transactionRef}", color = MintAccent, style = MaterialTheme.typography.labelLarge)
                    Text("Type: ${payment.paymentType.replace('_', ' ')}", color = TextPrimary)
                    payment.propertyTitle?.let { Text("Property: $it", color = TextMuted) }
                    Text("Provider: ${payment.provider}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onGoToDashboard,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("payment_success_dashboard_btn")
        ) { Text("View Dashboard", fontWeight = FontWeight.Bold) }

        if (payment?.propertyId != null) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { onViewProperty(payment.propertyId) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("View Property") }
        }
        if (payment?.paymentType == "booking") {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onViewTrips, modifier = Modifier.fillMaxWidth()) {
                Text("View My Trips")
            }
        }
    }
}

@Composable
fun PaymentCancelledScreen(
    reason: String?,
    onRetry: () -> Unit,
    onReturnHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(WarningRed.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Cancel, contentDescription = "Payment Cancelled", tint = WarningRed, modifier = Modifier.size(52.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("Payment Incomplete", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            text = reason ?: "Your checkout session was cancelled before payment completed.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) { Text("Retry Payment", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onReturnHome, modifier = Modifier.fillMaxWidth()) {
            Text("Return to Marketplace")
        }
    }
}
