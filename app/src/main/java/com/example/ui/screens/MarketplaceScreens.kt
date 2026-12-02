package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FavoriteItem
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceListing
import com.example.data.model.ReviewRecord
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalNexoraStrings
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.ListingArtImage
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.SandboxAmber
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldContainer

@Composable
fun MarketplaceScreen(
    listings: List<MarketplaceListing>,
    favorites: List<FavoriteItem>,
    onOpenListing: (String) -> Unit,
    onAddToCart: (MarketplaceListing) -> Unit,
    onToggleFavorite: (MarketplaceListing, Boolean) -> Unit
) {
    val strings = LocalNexoraStrings.current
    val lang = LocalAppLanguage.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MarketplaceCategory.ALL) }
    var selectedCity by remember { mutableStateOf("ALL") }
    var selectedType by remember { mutableStateOf("ALL") } // ALL, PRODUCT, SERVICE

    val cities = listOf("ALL", "Srinagar", "Jammu", "Anantnag", "Baramulla")
    val favIds = remember(favorites) { favorites.map { it.listingId }.toSet() }

    val filtered = remember(listings, searchQuery, selectedCategory, selectedCity, selectedType) {
        listings.filter { item ->
            val qMatch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.businessName.contains(searchQuery, ignoreCase = true) ||
                item.description.contains(searchQuery, ignoreCase = true)
            val catMatch = selectedCategory == MarketplaceCategory.ALL || item.category == selectedCategory.key
            val cityMatch = selectedCity == "ALL" || item.city.equals(selectedCity, ignoreCase = true)
            val typeMatch = selectedType == "ALL" || item.listingType == selectedType
            qMatch && catMatch && cityMatch && typeMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("marketplace_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "PRODUCT", "SERVICE")) { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = {
                            Text(
                                when (type) {
                                    "PRODUCT" -> "Products"
                                    "SERVICE" -> "Services"
                                    else -> strings.allCategories
                                }
                            )
                        }
                    )
                }
                items(cities) { city ->
                    FilterChip(
                        selected = selectedCity == city,
                        onClick = { selectedCity = city },
                        leadingIcon = if (city != "ALL") {
                            { Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        label = { Text(if (city == "ALL") strings.allCities else city) }
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MarketplaceCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.localizedLabel(lang.code)) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No matching products or services", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Try clearing filters or switching city.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { listing ->
                val isFav = favIds.contains(listing.id)
                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenListing(listing.id) }
                        .testTag("listing_card_${listing.id}")
                ) {
                    Column {
                        ListingArtImage(
                            imageKey = listing.imageKey,
                            contentDescription = listing.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp)
                        )
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = listing.listingType,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                    if (listing.businessVerified) VerifiedBadge(strings.verifiedBadge)
                                    if (listing.demoSeed) DemoDataBadge()
                                }
                                IconButton(onClick = { onToggleFavorite(listing, isFav) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = strings.favorites,
                                        tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = listing.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${listing.businessName} • ${listing.city} • ${listing.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "₹${listing.price.toLong()}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (listing.originalPrice > listing.price) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "₹${listing.originalPrice.toLong()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            textDecoration = TextDecoration.LineThrough,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "/ ${listing.unitLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (listing.listingType == "SERVICE") onOpenListing(listing.id)
                                        else onAddToCart(listing)
                                    },
                                    modifier = Modifier.testTag("quick_add_cart_${listing.id}")
                                ) {
                                    Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (listing.listingType == "SERVICE") strings.bookService else strings.addToCart)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ListingDetailScreen(
    listing: MarketplaceListing?,
    reviews: List<ReviewRecord>,
    isFavorite: Boolean,
    buyerName: String,
    onLoadReviews: (String) -> Unit,
    onAddToCart: (MarketplaceListing) -> Unit,
    onToggleFavorite: (MarketplaceListing, Boolean) -> Unit,
    onBookOrQuote: (MarketplaceListing, String, String, String, String) -> Unit,
    onChatSeller: (MarketplaceListing) -> Unit,
    onSubmitReview: (MarketplaceListing, String, Long, String) -> Unit,
    onReportListing: (MarketplaceListing, String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    if (listing == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Listing not found.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    LaunchedEffect(listing.id) { onLoadReviews(listing.id) }

    var showBookingDialog by remember { mutableStateOf<String?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reviewText by remember { mutableStateOf("") }
    var reviewStars by remember { mutableLongStateOf(5L) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ListingArtImage(
                imageKey = listing.imageKey,
                contentDescription = listing.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(listing.listingType, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                if (listing.businessVerified) VerifiedBadge(strings.verifiedBadge)
                if (listing.demoSeed) DemoDataBadge()
                StatusPill(
                    text = if (listing.stock > 0) "In Stock (${listing.stock})" else "Out of stock",
                    containerColor = VerifiedEmeraldContainer,
                    contentColor = VerifiedEmerald
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(listing.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "${listing.businessName} • ${listing.city} • ${listing.category}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "₹${listing.price.toLong()} / ${listing.unitLabel}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(listing.description, style = MaterialTheme.typography.bodyLarge)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAddToCart(listing) },
                    modifier = Modifier.weight(1f).testTag("detail_add_cart")
                ) {
                    Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addToCart)
                }
                IconButton(onClick = { onToggleFavorite(listing, isFavorite) }) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = strings.favorites,
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showBookingDialog = "APPOINTMENT" },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.bookService, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { showBookingDialog = "QUOTATION" },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.RequestQuote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.requestQuote, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onChatSeller(listing) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.chatSeller)
                }
                OutlinedButton(
                    onClick = { showReportDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.reportListing)
                }
            }
        }

        // Reviews Section
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reviews (${reviews.size})", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1L..5L).forEach { star ->
                            FilterChip(
                                selected = reviewStars == star,
                                onClick = { reviewStars = star },
                                label = { Text("$star★") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reviewText,
                        onValueChange = { reviewText = it },
                        label = { Text("Write a review") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (reviewText.isNotBlank()) {
                                onSubmitReview(listing, buyerName, reviewStars, reviewText)
                                reviewText = ""
                            }
                        }
                    ) {
                        Text(strings.submit)
                    }
                }
            }
        }

        items(reviews, key = { it.id }) { rev ->
            Surface(shape = RoundedCornerShape(14.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = SandboxAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${rev.rating}/5 • ${rev.authorName}", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    showBookingDialog?.let { bType ->
        var slot by remember { mutableStateOf("Tomorrow, 11:00 AM") }
        var city by remember { mutableStateOf(listing.city) }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBookingDialog = null },
            title = { Text(if (bType == "QUOTATION") strings.requestQuote else strings.bookService) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = slot, onValueChange = { slot = it }, label = { Text("Preferred Date & Time") })
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / Area") })
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Requirements / Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onBookOrQuote(listing, bType, slot, city, notes)
                    showBookingDialog = null
                }) { Text(strings.submit) }
            },
            dismissButton = {
                TextButton(onClick = { showBookingDialog = null }) { Text(strings.cancel) }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(strings.reportListing) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Describe issue or suspected fraud") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (reason.isNotBlank()) {
                        onReportListing(listing, reason)
                        showReportDialog = false
                    }
                }) { Text(strings.submit) }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
