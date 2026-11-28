package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfileEntity
import com.example.ui.components.AvatarCircle
import com.example.ui.components.WalletSummaryCard
import com.example.ui.viewmodel.ShareTimeUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    uiState: ShareTimeUiState,
    onUpdateProfile: (displayName: String, city: String, bio: String, offered: String, wanted: String) -> Unit,
    onOpenWalletLedger: () -> Unit,
    onOpenConversationById: (String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onSignOut: () -> Unit,
    onSoftDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val user = uiState.currentUser ?: return
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val offeredSkills = user.offeredSkillsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val wantedSkills = user.wantedSkillsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val myReviews = uiState.reviews.filter { it.revieweeId == user.id }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AvatarCircle(name = user.displayName, size = 58.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    text = "${user.city.ifBlank { "Community Member" }} • 18+ Verified",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("profile_edit_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit profile")
                            }
                        }

                        if (user.bio.isNotBlank()) {
                            Text(
                                text = user.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatPill("Rating", String.format("%.1f★", user.avgRating), Modifier.weight(1f))
                            StatPill("Given", "${user.exchangesGiven} (${String.format("%.1f", user.hoursGiven)}h)", Modifier.weight(1f))
                            StatPill("Received", "${user.exchangesReceived} (${String.format("%.1f", user.hoursReceived)}h)", Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                WalletSummaryCard(
                    wallet = uiState.wallet,
                    onOpenLedger = onOpenWalletLedger
                )
            }

            // Skills Section
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Skills I Offer", style = MaterialTheme.typography.titleMedium)
                        if (offeredSkills.isEmpty()) {
                            Text(
                                text = "Tap edit to add skills you can share.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                offeredSkills.forEach { skill ->
                                    AssistChip(onClick = { showEditDialog = true }, label = { Text(skill) })
                                }
                            }
                        }

                        Text("Skills I'm Looking For", style = MaterialTheme.typography.titleMedium)
                        if (wantedSkills.isEmpty()) {
                            Text(
                                text = "Add skills you want to learn for better Smart Matches.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                wantedSkills.forEach { skill ->
                                    AssistChip(onClick = { showEditDialog = true }, label = { Text(skill) })
                                }
                            }
                        }
                    }
                }
            }

            // Messages Inbox
            item {
                Text("Messages (${uiState.conversations.size})", style = MaterialTheme.typography.titleLarge)
            }

            if (uiState.conversations.isEmpty()) {
                item {
                    Text(
                        text = "No conversations yet. Message a neighbor from any listing or exchange.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(uiState.conversations, key = { it.id }) { conv ->
                    val otherId = if (conv.participantAId == user.id) conv.participantBId else conv.participantAId
                    val other = uiState.profilesById[otherId]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenConversationById(conv.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarCircle(name = other?.displayName ?: "Member", size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(other?.displayName ?: "Member", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = conv.lastMessagePreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Open chat")
                        }
                    }
                }
            }

            // Recent Reviews
            if (myReviews.isNotEmpty()) {
                item {
                    Text("Recent Reviews (${myReviews.size})", style = MaterialTheme.typography.titleLarge)
                }
                items(myReviews, key = { it.id }) { rev ->
                    val reviewer = uiState.profilesById[rev.reviewerId]
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(reviewer?.displayName ?: "Neighbor", style = MaterialTheme.typography.labelLarge)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Star, contentDescription = null)
                                    Text(" ${rev.rating}/5", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (rev.comment.isNotBlank()) {
                                Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Blocked Users
            if (uiState.blockedUserIds.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Block, contentDescription = null)
                                Text("  Blocked Users", style = MaterialTheme.typography.titleMedium)
                            }
                            uiState.blockedUserIds.forEach { blockedId ->
                                val blockedName = uiState.profilesById[blockedId]?.displayName ?: blockedId
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(blockedName, style = MaterialTheme.typography.bodyMedium)
                                    TextButton(onClick = { onUnblockUser(blockedId) }) {
                                        Text("Unblock")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Privacy & Account Actions
            item {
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
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Privacy & Security", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Locations are rounded to ~1 km. Wallet balances are protected by idempotency keys and double-entry ledger records.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenWalletLedger,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null)
                            Text("  Inspect Ledger & Audit Trail")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_signout_button")
                        ) {
                            Icon(Icons.Outlined.Logout, contentDescription = null)
                            Text("  Sign Out / Switch Account")
                        }
                        TextButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null)
                            Text("  Deactivate Account (GDPR)")
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            user = user,
            onDismiss = { showEditDialog = false },
            onSave = { name, city, bio, offered, wanted ->
                onUpdateProfile(name, city, bio, offered, wanted)
                showEditDialog = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Deactivate Account?") },
            text = { Text("Your profile will be soft-deleted and hidden from community listings. You can sign in as another member anytime.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onSoftDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Deactivate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EditProfileDialog(
    user: ProfileEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(user.displayName) }
    var city by remember { mutableStateOf(user.city) }
    var bio by remember { mutableStateOf(user.bio) }
    var offered by remember { mutableStateOf(user.offeredSkillsCsv) }
    var wanted by remember { mutableStateOf(user.wantedSkillsCsv) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile & Skills") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") })
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") })
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, minLines = 2)
                OutlinedTextField(value = offered, onValueChange = { offered = it }, label = { Text("Offered Skills") })
                OutlinedTextField(value = wanted, onValueChange = { wanted = it }, label = { Text("Wanted Skills") })
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, city, bio, offered, wanted) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
