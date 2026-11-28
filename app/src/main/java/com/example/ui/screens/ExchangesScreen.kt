package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.BookingEntity
import com.example.data.local.BookingEventEntity
import com.example.domain.BookingAction
import com.example.domain.BookingActor
import com.example.domain.BookingStateMachine
import com.example.domain.BookingStatus
import com.example.domain.DomainValidators
import com.example.ui.components.AvatarCircle
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.CreditPill
import com.example.ui.components.EmptyStateView
import com.example.ui.viewmodel.ShareTimeUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ExchangeTab(val label: String) {
    ACTIVE("Active"),
    PENDING("Pending"),
    HISTORY("History")
}

@Composable
fun ExchangesScreen(
    uiState: ShareTimeUiState,
    onTransitionBooking: (bookingId: String, action: BookingAction, counterMins: Int?, counterNote: String?) -> Unit,
    onOpenConversation: (otherUserId: String, listingId: String, bookingId: String) -> Unit,
    onSubmitReview: (bookingId: String, revieweeId: String, rating: Int, punctuality: Int, quality: Int, comment: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(ExchangeTab.ACTIVE) }
    var counterBooking by remember { mutableStateOf<BookingEntity?>(null) }
    var reviewBooking by remember { mutableStateOf<BookingEntity?>(null) }
    val currentUserId = uiState.currentUser?.id.orEmpty()

    val filteredBookings = remember(uiState.bookings, selectedTab) {
        uiState.bookings.filter { booking ->
            val st = runCatching { BookingStatus.valueOf(booking.status) }.getOrDefault(BookingStatus.PENDING)
            when (selectedTab) {
                ExchangeTab.ACTIVE -> st in setOf(
                    BookingStatus.ACCEPTED,
                    BookingStatus.CONFIRMED,
                    BookingStatus.IN_PROGRESS,
                    BookingStatus.AWAITING_CONFIRMATION,
                    BookingStatus.DISPUTED
                )
                ExchangeTab.PENDING -> st in setOf(BookingStatus.PENDING, BookingStatus.COUNTER_PROPOSED)
                ExchangeTab.HISTORY -> st.isTerminal
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "My Exchanges",
                    style = MaterialTheme.typography.headlineMedium
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ExchangeTab.entries.forEachIndexed { index, tab ->
                        SegmentedButton(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = ExchangeTab.entries.size),
                            modifier = Modifier.testTag("exchanges_tab_${tab.name}")
                        ) {
                            Text(tab.label)
                        }
                    }
                }
            }

            if (filteredBookings.isEmpty()) {
                EmptyStateView(
                    title = "No ${selectedTab.label.lowercase()} exchanges",
                    subtitle = "Explore community offers or publish a skill to start trading time."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredBookings, key = { it.id }) { booking ->
                        val isProvider = booking.providerId == currentUserId
                        val actor = if (isProvider) BookingActor.PROVIDER else BookingActor.REQUESTER
                        val status = runCatching { BookingStatus.valueOf(booking.status) }.getOrDefault(BookingStatus.PENDING)
                        val otherUserId = if (isProvider) booking.requesterId else booking.providerId
                        val otherProfile = uiState.profilesById[otherUserId]
                        val listingTitle = uiState.listings.find { it.listing.id == booking.listingId }?.listing?.title
                            ?: "Skill Exchange"
                        val events = uiState.bookingEventsByBookingId[booking.id].orEmpty()
                        val alreadyReviewed = uiState.reviews.any {
                            it.bookingId == booking.id && it.reviewerId == currentUserId
                        }

                        BookingCard(
                            booking = booking,
                            listingTitle = listingTitle,
                            otherName = otherProfile?.displayName ?: "Member",
                            isProvider = isProvider,
                            status = status,
                            actions = BookingStateMachine.availableActions(status, actor),
                            events = events,
                            canReview = status == BookingStatus.COMPLETED && !alreadyReviewed,
                            onAction = { action ->
                                if (action == BookingAction.COUNTER) {
                                    counterBooking = booking
                                } else {
                                    onTransitionBooking(booking.id, action, null, null)
                                }
                            },
                            onMessage = {
                                onOpenConversation(otherUserId, booking.listingId, booking.id)
                            },
                            onReview = { reviewBooking = booking }
                        )
                    }
                }
            }
        }
    }

    counterBooking?.let { target ->
        CounterProposalDialog(
            initialMinutes = target.durationMinutes,
            onDismiss = { counterBooking = null },
            onSubmit = { mins, note ->
                onTransitionBooking(target.id, BookingAction.COUNTER, mins, note)
                counterBooking = null
            }
        )
    }

    reviewBooking?.let { target ->
        val revieweeId = if (target.providerId == currentUserId) target.requesterId else target.providerId
        val revieweeName = uiState.profilesById[revieweeId]?.displayName ?: "Neighbor"
        LeaveReviewDialog(
            revieweeName = revieweeName,
            onDismiss = { reviewBooking = null },
            onSubmit = { rating, punctuality, quality, comment ->
                onSubmitReview(target.id, revieweeId, rating, punctuality, quality, comment)
                reviewBooking = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookingCard(
    booking: BookingEntity,
    listingTitle: String,
    otherName: String,
    isProvider: Boolean,
    status: BookingStatus,
    actions: List<BookingAction>,
    events: List<BookingEventEntity>,
    canReview: Boolean,
    onAction: (BookingAction) -> Unit,
    onMessage: () -> Unit,
    onReview: () -> Unit
) {
    var showHistory by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_card_${booking.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isProvider) "YOU PROVIDE" else "YOU REQUESTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                BookingStatusBadge(status = status)
            }

            Text(
                text = listingTitle,
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarCircle(name = otherName, size = 32.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "With $otherName",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = dateFormat.format(Date(booking.proposedDateMillis)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CreditPill(credits = booking.durationMinutes)
            }

            if (booking.notes.isNotBlank()) {
                Text(
                    text = "\"${booking.notes}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (status == BookingStatus.COUNTER_PROPOSED && booking.counterDurationMinutes != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Counter-proposal: ${DomainValidators.formatCredits(booking.counterDurationMinutes)} — ${booking.counterNotes.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (actions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    actions.forEach { action ->
                        val isPrimary = action in setOf(
                            BookingAction.ACCEPT,
                            BookingAction.CONFIRM,
                            BookingAction.START,
                            BookingAction.COMPLETE_PROVIDER,
                            BookingAction.COMPLETE_REQUESTER
                        )
                        if (isPrimary) {
                            Button(
                                onClick = { onAction(action) },
                                modifier = Modifier.testTag("booking_action_${booking.id}_${action.name}")
                            ) {
                                Text(action.label)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onAction(action) },
                                modifier = Modifier.testTag("booking_action_${booking.id}_${action.name}")
                            ) {
                                Text(action.label)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onMessage) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null)
                    Text("  Message")
                }

                if (canReview) {
                    Button(
                        onClick = onReview,
                        modifier = Modifier.testTag("booking_review_btn_${booking.id}")
                    ) {
                        Icon(Icons.Outlined.StarOutline, contentDescription = null)
                        Text("  Leave Review")
                    }
                } else if (events.isNotEmpty()) {
                    TextButton(onClick = { showHistory = !showHistory }) {
                        Icon(Icons.Outlined.History, contentDescription = null)
                        Text(if (showHistory) " Hide Audit" else " Audit Log (${events.size})")
                    }
                }
            }

            if (showHistory && events.isNotEmpty()) {
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    events.forEach { ev ->
                        Text(
                            text = "• ${ev.fromStatus} → ${ev.toStatus}: ${ev.note}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CounterProposalDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    var minutes by remember { mutableIntStateOf(initialMinutes) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Propose New Duration") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 45, 60, 90, 120).forEach { m ->
                        FilterChip(
                            selected = minutes == m,
                            onClick = { minutes = m },
                            label = { Text("${m}m") }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reason / Suggested time") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(minutes, note) }) {
                Text("Send Proposal")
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
private fun LeaveReviewDialog(
    revieweeName: String,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, punctuality: Int, quality: Int, comment: String) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var punctuality by remember { mutableIntStateOf(5) }
    var quality by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review $revieweeName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Overall Rating: $rating / 5", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { star ->
                        FilterChip(
                            selected = rating == star,
                            onClick = { rating = star },
                            label = { Text("$star★") }
                        )
                    }
                }
                Text("Punctuality: $punctuality / 5", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { star ->
                        FilterChip(
                            selected = punctuality == star,
                            onClick = { punctuality = star },
                            label = { Text("$star") }
                        )
                    }
                }
                Text("Quality: $quality / 5", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { star ->
                        FilterChip(
                            selected = quality == star,
                            onClick = { quality = star },
                            label = { Text("$star") }
                        )
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Share how the exchange went") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(rating, punctuality, quality, comment) }) {
                Text("Submit Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
