package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.ListingType
import com.example.domain.Modality
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ListingCard
import com.example.ui.viewmodel.ShareTimeUiState

@Composable
fun ExploreScreen(
    uiState: ShareTimeUiState,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterChange: (ListingType?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onModalityFilterChange: (Modality?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenListing: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val filter = uiState.exploreFilter

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Explore Skills",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    if (filter.query.isNotEmpty() || filter.typeFilter != null ||
                        filter.categoryId != null || filter.modality != null || filter.favoritesOnly
                    ) {
                        TextButton(onClick = onClearFilters) {
                            Text("Reset")
                        }
                    }
                }

                OutlinedTextField(
                    value = filter.query,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search guitar, Kotlin, sourdough, city...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filter.query.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )

                val typeOptions = listOf(null to "All", ListingType.OFFER to "Offers", ListingType.REQUEST to "Requests")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    typeOptions.forEachIndexed { index, (type, label) ->
                        SegmentedButton(
                            selected = filter.typeFilter == type,
                            onClick = { onTypeFilterChange(type) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = typeOptions.size),
                            modifier = Modifier.testTag("explore_type_$label")
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            // Modality + Favorites row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filter.favoritesOnly,
                        onClick = onToggleFavoritesOnly,
                        leadingIcon = {
                            Icon(
                                imageVector = if (filter.favoritesOnly) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = null
                            )
                        },
                        label = { Text("Saved") },
                        modifier = Modifier.testTag("explore_filter_favorites")
                    )
                }
                items(Modality.entries) { mod ->
                    FilterChip(
                        selected = filter.modality == mod,
                        onClick = {
                            onModalityFilterChange(if (filter.modality == mod) null else mod)
                        },
                        label = { Text(mod.label) },
                        modifier = Modifier.testTag("explore_modality_${mod.name}")
                    )
                }
            }

            // Categories row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filter.categoryId == null,
                        onClick = { onCategoryFilterChange(null) },
                        label = { Text("All Categories") }
                    )
                }
                items(uiState.categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = filter.categoryId == cat.id,
                        onClick = {
                            onCategoryFilterChange(if (filter.categoryId == cat.id) null else cat.id)
                        },
                        label = { Text(cat.name) },
                        modifier = Modifier.testTag("explore_cat_${cat.slug}")
                    )
                }
            }

            if (uiState.filteredListings.isEmpty()) {
                EmptyStateView(
                    title = "No matching listings",
                    subtitle = "Try broadening your search or clearing filters to discover more community exchanges."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.filteredListings, key = { it.listing.id }) { item ->
                        ListingCard(
                            item = item,
                            onClick = { onOpenListing(item.listing.id) },
                            onToggleFavorite = { onToggleFavorite(item.listing.id, item.isFavorite) }
                        )
                    }
                }
            }
        }
    }
}
