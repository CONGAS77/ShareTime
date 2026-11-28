package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ListingCard
import com.example.ui.components.WalletSummaryCard
import com.example.ui.viewmodel.ShareTimeUiState

@Composable
fun HomeScreen(
    uiState: ShareTimeUiState,
    onOpenListing: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onOpenWalletLedger: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSelectCategoryExplore: (String) -> Unit,
    onOpenExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUser = uiState.currentUser
    val smartMatches = uiState.listings
        .filter { it.listing.ownerId != currentUser?.id }
        .sortedByDescending { it.match.score }
        .take(3)

    val recentListings = uiState.listings
        .sortedByDescending { it.listing.createdAt }
        .take(6)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Greeting + Notifications
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hello, ${currentUser?.displayName ?: "Neighbor"}",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = if (currentUser?.city?.isNotBlank() == true) {
                                "${currentUser.city} • Your Time. Your Value."
                            } else {
                                "Your Time. Your Value."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (uiState.unreadNotificationsCount > 0) {
                                    Badge {
                                        Text("${uiState.unreadNotificationsCount}")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications"
                            )
                        }
                    }
                }
            }

            // Wallet Summary Card
            item {
                WalletSummaryCard(
                    wallet = uiState.wallet,
                    onOpenLedger = onOpenWalletLedger
                )
            }

            // Community Banner
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_sharetime),
                            contentDescription = "Community skill exchange",
                            modifier = Modifier
                                .weight(1f)
                                .height(86.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(
                            modifier = Modifier.weight(1.3f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Equal Time Economy",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Every skill is valued equally: 1 minute shared equals 1 credit earned.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Categories Quick Strip
            if (uiState.categories.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Browse Categories",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(onClick = onOpenExplore) {
                                Text("See all")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.categories, key = { it.id }) { cat ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onSelectCategoryExplore(cat.id) },
                                    label = { Text(cat.name) },
                                    modifier = Modifier.testTag("home_category_${cat.slug}")
                                )
                            }
                        }
                    }
                }
            }

            // Smart Matches Section
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Smart Matches For You",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            if (smartMatches.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No matches yet",
                        subtitle = "Add your offered and wanted skills on your profile to get tailored matches."
                    )
                }
            } else {
                items(smartMatches, key = { "match_${it.listing.id}" }) { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ListingCard(
                            item = item,
                            onClick = { onOpenListing(item.listing.id) },
                            onToggleFavorite = { onToggleFavorite(item.listing.id, item.isFavorite) }
                        )
                        if (item.match.reasons.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "Why it matches: ${item.match.reasons.joinToString(" • ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Recent Community Listings
            item {
                Text(
                    text = "Latest in Your Community",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(recentListings, key = { "recent_${it.listing.id}" }) { item ->
                ListingCard(
                    item = item,
                    onClick = { onOpenListing(item.listing.id) },
                    onToggleFavorite = { onToggleFavorite(item.listing.id, item.isFavorite) }
                )
            }
        }
    }
}
