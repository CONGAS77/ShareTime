package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val email: String,
    val displayName: String,
    val bio: String,
    val city: String,
    val approxLat: Double?,
    val approxLng: Double?,
    val role: String = "user",
    val avgRating: Double = 5.0,
    val totalReviews: Int = 0,
    val exchangesGiven: Int = 0,
    val exchangesReceived: Int = 0,
    val hoursGiven: Double = 0.0,
    val hoursReceived: Double = 0.0,
    val offeredSkillsCsv: String = "",
    val wantedSkillsCsv: String = "",
    val isAdultVerified: Boolean = true,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val slug: String,
    val iconKey: String,
    val colorHex: String
)

@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val categoryId: String,
    val title: String,
    val description: String,
    val type: String, // OFFER | REQUEST
    val durationMinutes: Int,
    val modality: String, // IN_PERSON | REMOTE | HYBRID
    val status: String = "PUBLISHED", // PUBLISHED | PAUSED | ARCHIVED
    val locationLabel: String,
    val approxLat: Double?,
    val approxLng: Double?,
    val availabilityNote: String = "",
    val imageUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "favorites",
    primaryKeys = ["userId", "listingId"]
)
data class FavoriteEntity(
    val userId: String,
    val listingId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val requesterId: String,
    val providerId: String,
    val durationMinutes: Int,
    val proposedDateMillis: Long,
    val notes: String,
    val status: String,
    val counterDurationMinutes: Int? = null,
    val counterNotes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "booking_events")
data class BookingEventEntity(
    @PrimaryKey val id: String,
    val bookingId: String,
    val actorId: String,
    val action: String,
    val fromStatus: String,
    val toStatus: String,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val balanceAvailable: Int,
    val balanceReserved: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wallet_transactions",
    indices = [Index(value = ["idempotencyKey"], unique = true)]
)
data class WalletTransactionEntity(
    @PrimaryKey val id: String,
    val walletId: String,
    val bookingId: String?,
    val idempotencyKey: String,
    val type: String, // WELCOME_BONUS | RESERVE | REFUND | DEBIT | CREDIT
    val amount: Int,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ledger_entries")
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val debitWalletId: String,
    val creditWalletId: String,
    val bookingId: String,
    val amount: Int,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "credit_reservations")
data class CreditReservationEntity(
    @PrimaryKey val id: String,
    val bookingId: String,
    val walletId: String,
    val amount: Int,
    val status: String, // RESERVED | SETTLED | REFUNDED
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val listingId: String?,
    val bookingId: String?,
    val participantAId: String,
    val participantBId: String,
    val lastMessagePreview: String,
    val lastMessageAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reviews",
    indices = [Index(value = ["bookingId", "reviewerId"], unique = true)]
)
data class ReviewEntity(
    @PrimaryKey val id: String,
    val bookingId: String,
    val reviewerId: String,
    val revieweeId: String,
    val rating: Int,
    val punctuality: Int,
    val quality: Int,
    val comment: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val type: String,
    val referenceId: String?,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val reporterId: String,
    val targetUserId: String,
    val listingId: String?,
    val reason: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "blocks",
    primaryKeys = ["blockerId", "blockedUserId"]
)
data class BlockEntity(
    val blockerId: String,
    val blockedUserId: String,
    val createdAt: Long = System.currentTimeMillis()
)
