package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.core.BusinessEngine
import com.example.core.CountryOption
import com.example.core.GlobalCatalog
import com.example.data.model.Property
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

@Composable
fun PropertyImage(
    imageRef: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val drawableRes = when (imageRef) {
        "res://img_hero_estate" -> R.drawable.img_hero_estate
        "res://img_nairobi_penthouse" -> R.drawable.img_nairobi_penthouse
        "res://img_diani_villa" -> R.drawable.img_diani_villa
        "res://img_highland_land" -> R.drawable.img_highland_land
        else -> null
    }
    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else if (imageRef.isBlank()) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_estate),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        AsyncImage(
            model = imageRef,
            contentDescription = contentDescription,
            placeholder = painterResource(id = R.drawable.img_hero_estate),
            error = painterResource(id = R.drawable.img_nairobi_penthouse),
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

@Composable
fun PromotionBadge(label: String) {
    val (bgColor, textColor) = when (label) {
        "Top Placement" -> GoldAccent to ObsidianBg
        "Premium" -> EmeraldPrimary to ObsidianBg
        else -> SurfaceElevated to MintAccent
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PropertyCard(
    property: Property,
    isFavorited: Boolean,
    isListView: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val promoLabel = remember(property.promotionPlan, property.promotionStatus, property.promotionExpiresAt) {
        BusinessEngine.effectivePromotionLabel(property)
    }
    val flag = remember(property.country) { GlobalCatalog.flagForCountry(property.country) }
    val priceUnit = when (property.category) {
        "Vacation", "Outings" -> "/ night"
        "Rent" -> "/ month"
        else -> ""
    }

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (promoLabel == "Top Placement") 1.5.dp else 1.dp,
            color = if (promoLabel == "Top Placement") GoldAccent.copy(alpha = 0.7f) else BorderSubtle
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("property_card_${property.id}")
    ) {
        if (isListView) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    PropertyImage(
                        imageRef = property.coverImageUrl,
                        contentDescription = property.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (promoLabel != null) {
                        Box(modifier = Modifier.padding(6.dp)) {
                            PromotionBadge(promoLabel)
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = property.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("favorite_btn_${property.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFavorited) "Remove from favorites" else "Save property",
                                tint = if (isFavorited) WarningRed else TextMuted
                            )
                        }
                    }
                    Text(
                        text = property.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$flag ${property.location}, ${property.country}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${BusinessEngine.formatMoney(property.price, property.currency)} $priceUnit",
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        if (property.reviewCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "${"%.1f".format(property.ratingAvg)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    PropertyImage(
                        imageRef = property.coverImageUrl,
                        contentDescription = property.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = property.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (promoLabel != null) {
                                PromotionBadge(promoLabel)
                            }
                            if (property.demoListing) {
                                Surface(
                                    color = InfoBlue.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "SAMPLE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfoBlue,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = ObsidianBg.copy(alpha = 0.72f)
                        ) {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("favorite_btn_${property.id}")
                            ) {
                                Icon(
                                    imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = if (isFavorited) "Remove favorite" else "Save property",
                                    tint = if (isFavorited) WarningRed else TextPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "${BusinessEngine.formatMoney(property.price, property.currency)} $priceUnit",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (property.reviewCount > 0) {
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${"%.1f".format(property.ratingAvg)} (${property.reviewCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = property.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$flag ${property.location}, ${property.country}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (property.category == "Land" || property.propertyType == "Land") {
                            Text(
                                text = "Plot: ${property.size} ${property.sizeUnit}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent
                            )
                            if (!property.landTenure.isNullOrBlank()) {
                                Text(
                                    text = property.landTenure,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextMuted
                                )
                            }
                        } else {
                            StatPill(Icons.Default.Bed, "${property.bedrooms} Beds")
                            StatPill(Icons.Default.Bathtub, "${property.bathrooms} Baths")
                            StatPill(Icons.Default.Group, "${property.guests} Guests")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = TextMuted, modifier = Modifier.size(15.dp))
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = TextMuted)
    }
}

@Composable
fun CountrySelectorDialog(
    includeAllCountries: Boolean,
    selectedCountry: String,
    onSelect: (CountryOption) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val source = if (includeAllCountries) GlobalCatalog.countries else GlobalCatalog.selectableCountries
    val filtered = remember(search, source) {
        if (search.isBlank()) source
        else source.filter { it.name.contains(search, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Select Country", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search countries") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(filtered) { country ->
                        val active = country.name.equals(selectedCountry, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) EmeraldPrimary.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { onSelect(country) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${country.flag}  ${country.name}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (active) MintAccent else TextPrimary
                            )
                            Text(
                                text = country.defaultCurrency,
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun PropertyLocationMapCard(
    property: Property,
    modifier: Modifier = Modifier
) {
    val boundaryPoints = remember(property.landBoundaryGeoJson) {
        parseBoundaryCoords(property.landBoundaryGeoJson)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceSecondary)
            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Approximate Location & Plot Map", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
                text = "${"%.4f".format(property.latitude)}, ${"%.4f".format(property.longitude)}",
                style = MaterialTheme.typography.labelSmall,
                color = GoldAccent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianBg)
                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stepX = size.width / 6f
                val stepY = size.height / 4f
                for (i in 1..5) {
                    drawLine(
                        color = BorderSubtle,
                        start = Offset(stepX * i, 0f),
                        end = Offset(stepX * i, size.height),
                        strokeWidth = 1f
                    )
                }
                for (j in 1..3) {
                    drawLine(
                        color = BorderSubtle,
                        start = Offset(0f, stepY * j),
                        end = Offset(size.width, stepY * j),
                        strokeWidth = 1f
                    )
                }
                val center = Offset(size.width / 2f, size.height / 2f)
                // Privacy radius ring for residential properties
                drawCircle(
                    color = EmeraldPrimary.copy(alpha = 0.14f),
                    radius = 52f,
                    center = center
                )
                drawCircle(
                    color = EmeraldPrimary,
                    radius = 52f,
                    center = center,
                    style = Stroke(width = 2f)
                )
                if (boundaryPoints.size >= 3) {
                    val minLat = boundaryPoints.minOf { it.first }
                    val maxLat = boundaryPoints.maxOf { it.first }
                    val minLng = boundaryPoints.minOf { it.second }
                    val maxLng = boundaryPoints.maxOf { it.second }
                    val spanLat = (maxLat - minLat).coerceAtLeast(0.0005)
                    val spanLng = (maxLng - minLng).coerceAtLeast(0.0005)
                    val pad = 42f
                    val path = Path()
                    boundaryPoints.forEachIndexed { idx, (lat, lng) ->
                        val x = pad + ((lng - minLng) / spanLng).toFloat() * (size.width - pad * 2)
                        val y = size.height - pad - ((lat - minLat) / spanLat).toFloat() * (size.height - pad * 2)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path, color = GoldAccent.copy(alpha = 0.25f))
                    drawPath(path, color = GoldAccent, style = Stroke(width = 3f))
                }
                drawCircle(color = GoldAccent, radius = 9f, center = center)
            }
            Text(
                text = if (boundaryPoints.size >= 3) "Plot boundary mapped (${boundaryPoints.size} vertices)"
                else "Privacy zone • ${property.city}, ${property.country}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            )
        }
    }
}

private fun parseBoundaryCoords(raw: String?): List<Pair<Double, Double>> {
    if (raw.isNullOrBlank()) return emptyList()
    val regex = Regex("\\[\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\]")
    return regex.findAll(raw).mapNotNull { m ->
        val lat = m.groupValues[1].toDoubleOrNull()
        val lng = m.groupValues[2].toDoubleOrNull()
        if (lat != null && lng != null) lat to lng else null
    }.toList()
}

@Composable
fun SharePropertyDialog(
    property: Property,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val baseUrl = runCatching { BuildConfig.APP_URL }.getOrDefault("https://globalestates.app")
    val canonicalUrl = "$baseUrl/properties/${property.id}"
    val shareText = "${property.title} in ${property.location}, ${property.country} — ${BusinessEngine.formatMoney(property.price, property.currency)}\n$canonicalUrl"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Share Property", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(canonicalUrl, style = MaterialTheme.typography.bodySmall, color = MintAccent)
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=${Uri.encode(shareText)}"))
                        runCatching { context.startActivity(intent) }
                            .onFailure { onMessage("WhatsApp not installed.") }
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Share via WhatsApp") }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.facebook.com/sharer/sharer.php?u=${Uri.encode(canonicalUrl)}")
                        )
                        runCatching { context.startActivity(intent) }
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Share via Facebook") }
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Global Estates Link", canonicalUrl))
                        onMessage("Canonical link copied to clipboard.")
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Canonical Link")
                }
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, property.title)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Native Mobile Share")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalEstatesFooter(
    selectedCountry: String,
    selectedLanguage: String,
    onCountryClick: () -> Unit,
    onLanguageSelected: (String) -> Unit,
    onListPropertyClick: () -> Unit
) {
    var infoTopic by remember { mutableStateOf<String?>(null) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceSecondary)
            .border(1.dp, BorderSubtle)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("GLOBAL ESTATES", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
        Text(
            text = "“Extraordinary places. Endless possibilities.”",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("About", "Contact", "Help", "Privacy", "Terms", "Cookies", "Careers").forEach { link ->
                TextButton(onClick = { infoTopic = link }) {
                    Text(link, color = TextMuted)
                }
            }
            TextButton(onClick = onListPropertyClick) {
                Text("List Your Property", color = MintAccent, fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(color = BorderSubtle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onCountryClick, modifier = Modifier.weight(1f)) {
                Text("${GlobalCatalog.flagForCountry(selectedCountry)} $selectedCountry", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = { showLanguageDialog = true }, modifier = Modifier.weight(1f)) {
                Text("🌐 $selectedLanguage", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Select Language", color = TextPrimary) },
            text = {
                Column {
                    GlobalCatalog.languages.forEach { lang ->
                        TextButton(
                            onClick = {
                                onLanguageSelected(lang)
                                showLanguageDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(lang, color = if (lang == selectedLanguage) MintAccent else TextPrimary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguageDialog = false }) { Text("Close") } }
        )
    }

    if (infoTopic != null) {
        val body = when (infoTopic) {
            "About" -> "Global Estates connects discerning travelers, buyers, landlords, and real estate agencies across Kenya and international markets."
            "Contact" -> "Global Concierge Desk: concierge@globalestates.app • Verified Owner & Agency Support 24/7."
            "Help" -> "Browse listings, save favorites, check real-time availability calendars, and submit enquiries or bookings directly."
            "Privacy" -> "Your personal profile, email, and payment metadata are protected by zero-trust Firestore security rules and Google Identity."
            "Terms" -> "Vacation and outing bookings include configurable platform commission calculated server-side. Land listings display owner-supplied tenure records."
            "Cookies" -> "Global Estates stores session preferences securely via Android DataStore and Firebase Authentication."
            else -> "We partner with premier brokers, hospitality hosts, and engineers worldwide."
        }
        AlertDialog(
            onDismissRequest = { infoTopic = null },
            containerColor = SurfaceDark,
            title = { Text("Global Estates — $infoTopic", color = GoldAccent) },
            text = { Text(body, color = TextPrimary) },
            confirmButton = { TextButton(onClick = { infoTopic = null }) { Text("OK") } }
        )
    }
}
