package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ListingEntity
import com.example.domain.DomainValidators
import com.example.domain.ListingType
import com.example.domain.Modality
import com.example.ui.components.AvatarCircle
import com.example.ui.components.CreditPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnCoralContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.viewmodel.ShareTimeUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListingDetailScreen(
    listingId: String,
    uiState: ShareTimeUiState,
    onBack: () -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onRequestBooking: (ListingEntity, Long, String) -> Unit,
    onMessageOwner: (ownerId: String, listingId: String) -> Unit,
    onReport: (targetUserId: String, listingId: String, reason: String, details: String) -> Unit,
    onBlockUser: (targetUserId: String) -> Unit
) {
    val enriched = uiState.listings.find { it.listing.id == listingId }
    val currentUserId = uiState.currentUser?.id.orEmpty()
    var showMenu by remember { mutableStateOf(false) }
    var showBookingDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Listing Details") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("listing_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (enriched != null) {
                        IconButton(
                            onClick = { onToggleFavorite(enriched.listing.id, enriched.isFavorite) },
                            modifier = Modifier.testTag("listing_detail_fav")
                        ) {
                            Icon(
                                imageVector = if (enriched.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Toggle favorite"
                            )
                        }
                        if (enriched.listing.ownerId != currentUserId) {
                            Box {
                                IconButton(onClick = { showMenu = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                                }
                                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Report Listing") },
                                        onClick = {
                                            showMenu = false
                                            showReportDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Block User") },
                                        onClick = {
                                            showMenu = false
                                            onBlockUser(enriched.listing.ownerId)
                                            onBack()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (enriched == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Listing is no longer available.")
            }
            return@Scaffold
        }

        val listing = enriched.listing
        val owner = enriched.owner
        val isOffer = listing.type == ListingType.OFFER.name
        val isOwnListing = listing.ownerId == currentUserId
        val modality = runCatching { Modality.valueOf(listing.modality) }.getOrDefault(Modality.IN_PERSON)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!listing.imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = listing.imageUri,
                        contentDescription = listing.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (isOffer) MintContainer else CoralContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isOffer) "SERVICE OFFER" else "HELP REQUEST",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOffer) OnMintContainer else OnCoralContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    enriched.category?.let { cat ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    CreditPill(credits = listing.durationMinutes)
                }

                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.headlineMedium
                )

                Text(
                    text = listing.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Smart Match Explanation
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Smart Match Score: ${enriched.match.score}%",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = enriched.match.reasons.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Logistics Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null)
                            Column {
                                Text(
                                    text = "${modality.label} • ${listing.locationLabel}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Privacy-rounded to ~1 km radius",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (listing.availabilityNote.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null)
                                Text(
                                    text = "Availability: ${listing.availabilityNote}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                // Owner Card
                owner?.let { prof ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarCircle(name = prof.displayName, size = 48.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prof.displayName, style = MaterialTheme.typography.titleMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = AmberPending)
                                        Text(
                                            text = " ${String.format("%.1f", prof.avgRating)} (${prof.totalReviews} reviews) • ${prof.exchangesGiven} given",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (prof.bio.isNotBlank()) {
                                Text(
                                    text = prof.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (!isOwnListing) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onMessageOwner(listing.ownerId, listing.id) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("listing_message_button")
                        ) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null)
                            Text("  Message")
                        }
                        Button(
                            onClick = { showBookingDialog = true },
                            modifier = Modifier
                                .weight(1.4f)
                                .height(50.dp)
                                .testTag("listing_book_button")
                        ) {
                            Text(if (isOffer) "Request (${listing.durationMinutes} cr)" else "Offer to Help")
                        }
                    }
                }
            }
        }

        if (showBookingDialog) {
            BookExchangeDialog(
                listing = listing,
                availableCredits = uiState.wallet?.balanceAvailable ?: 0,
                onDismiss = { showBookingDialog = false },
                onConfirm = { dateMillis, notes ->
                    onRequestBooking(listing, dateMillis, notes)
                    showBookingDialog = false
                }
            )
        }

        if (showReportDialog) {
            ReportDialog(
                onDismiss = { showReportDialog = false },
                onSubmit = { reason, details ->
                    onReport(listing.ownerId, listing.id, reason, details)
                    showReportDialog = false
                }
            )
        }
    }
}

@Composable
private fun BookExchangeDialog(
    listing: ListingEntity,
    availableCredits: Int,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val slotOptions = remember(now) {
        listOf(
            "Tomorrow 10:00 AM" to (now + 24 * 3_600_000L),
            "In 2 days 5:30 PM" to (now + 48 * 3_600_000L),
            "This Weekend" to (now + 72 * 3_600_000L)
        )
    }
    var selectedSlotIndex by remember { mutableIntStateOf(0) }
    var notes by remember { mutableStateOf("") }
    val isOffer = listing.type == ListingType.OFFER.name
    val sufficient = !isOffer || availableCredits >= listing.durationMinutes

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isOffer) "Request Exchange" else "Offer to Help") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${listing.title} • ${DomainValidators.formatCredits(listing.durationMinutes)}",
                    style = MaterialTheme.typography.titleSmall
                )
                if (isOffer) {
                    Text(
                        text = if (sufficient) {
                            "Credits ($availableCredits available) will be reserved only when the provider accepts."
                        } else {
                            "Insufficient credits: ${listing.durationMinutes} cr required, you have $availableCredits cr."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (sufficient) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                }
                Text("Proposed Time", style = MaterialTheme.typography.labelLarge)
                slotOptions.forEachIndexed { idx, (label, _) ->
                    FilterChip(
                        selected = selectedSlotIndex == idx,
                        onClick = { selectedSlotIndex = idx },
                        label = { Text(label) }
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note to neighbor") },
                    placeholder = { Text("Share your goals or preferred spot") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(slotOptions[selectedSlotIndex].second, notes) },
                enabled = sufficient,
                modifier = Modifier.testTag("confirm_booking_request_btn")
            ) {
                Text("Send Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ReportDialog(
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = listOf("Inappropriate content", "Spam / commercial ad", "Safety concern", "Other")
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Content") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        label = { Text(reason) }
                    )
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Additional details") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(selectedReason, details) }) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
