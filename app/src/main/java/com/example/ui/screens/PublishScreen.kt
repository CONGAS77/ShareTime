package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.domain.DomainValidators
import com.example.domain.ListingType
import com.example.domain.Modality
import com.example.ui.viewmodel.ShareTimeUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishScreen(
    uiState: ShareTimeUiState,
    onPublish: (
        categoryId: String,
        title: String,
        description: String,
        type: ListingType,
        durationMinutes: Int,
        modality: Modality,
        locationLabel: String,
        rawLat: Double?,
        rawLng: Double?,
        availabilityNote: String,
        imageUri: String?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(ListingType.OFFER) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategoryId by remember(uiState.categories) {
        mutableStateOf(uiState.categories.firstOrNull()?.id ?: "cat_tech")
    }
    var durationMinutes by remember { mutableIntStateOf(45) }
    var modality by remember { mutableStateOf(Modality.HYBRID) }
    var locationLabel by remember(uiState.currentUser?.city) {
        mutableStateOf(uiState.currentUser?.city.orEmpty())
    }
    var approxCoords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var locationHint by remember { mutableStateOf<String?>(null) }
    var availabilityNote by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageUri = uri.toString()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val coords = readApproximateDeviceLocation(context)
            if (coords != null) {
                val sanitized = DomainValidators.sanitizeLocationForDisplay(coords.first, coords.second)
                approxCoords = sanitized
                locationHint = "Approx. coordinates locked (~1 km radius: ${sanitized.first}, ${sanitized.second})"
            } else {
                locationHint = "Location unavailable on device; using your city label."
            }
        } else {
            locationHint = "Location permission declined; only your city label will be shown."
        }
    }

    val durations = listOf(15, 30, 45, 60, 90, 120)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Publish an Exchange",
                style = MaterialTheme.typography.headlineMedium
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ListingType.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = type == item,
                        onClick = { type = item },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = ListingType.entries.size),
                        modifier = Modifier.testTag("publish_type_${item.name}")
                    ) {
                        Text(if (item == ListingType.OFFER) "I Can Offer" else "I Need Help")
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Listing Title") },
                        placeholder = {
                            Text(
                                if (type == ListingType.OFFER) "e.g. Beginner Guitar Lesson"
                                else "e.g. Help Setting Up Balcony Herbs"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_title_input")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        placeholder = { Text("Describe what is included, level, or tools needed...") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_description_input")
                    )

                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Duration (${DomainValidators.formatCredits(durationMinutes)})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        durations.forEach { mins ->
                            FilterChip(
                                selected = durationMinutes == mins,
                                onClick = { durationMinutes = mins },
                                label = { Text("${mins}m") },
                                modifier = Modifier.testTag("publish_duration_$mins")
                            )
                        }
                    }

                    Text("Modality", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Modality.entries.forEach { mod ->
                            FilterChip(
                                selected = modality == mod,
                                onClick = { modality = mod },
                                label = { Text(mod.label) },
                                modifier = Modifier.testTag("publish_modality_${mod.name}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = locationLabel,
                        onValueChange = { locationLabel = it },
                        label = { Text("Neighborhood / City") },
                        placeholder = { Text("e.g. Pearl District, Portland") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_location_input")
                    )

                    OutlinedButton(
                        onClick = {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                val coords = readApproximateDeviceLocation(context)
                                if (coords != null) {
                                    val sanitized = DomainValidators.sanitizeLocationForDisplay(coords.first, coords.second)
                                    approxCoords = sanitized
                                    locationHint = "Approx. coordinates locked (~1 km radius: ${sanitized.first}, ${sanitized.second})"
                                } else {
                                    locationHint = "Location unavailable on device; using your city label."
                                }
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null)
                        Text("  Attach Approximate Area (~1 km privacy)")
                    }

                    locationHint?.let { hint ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = availabilityNote,
                        onValueChange = { availabilityNote = it },
                        label = { Text("Availability (optional)") },
                        placeholder = { Text("e.g. Weekday evenings or Saturday mornings") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                        Text(if (imageUri == null) "  Add Photo (Optional)" else "  Change Photo")
                    }

                    imageUri?.let { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Selected listing photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onPublish(
                        selectedCategoryId,
                        title,
                        description,
                        type,
                        durationMinutes,
                        modality,
                        locationLabel,
                        approxCoords?.first,
                        approxCoords?.second,
                        availabilityNote,
                        imageUri
                    )
                    title = ""
                    description = ""
                    availabilityNote = ""
                    imageUri = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("publish_submit_button")
            ) {
                Text("Publish Listing")
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun readApproximateDeviceLocation(context: Context): Pair<Double, Double>? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    for (p in providers) {
        val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
        if (loc != null) {
            return loc.latitude to loc.longitude
        }
    }
    return null
}
