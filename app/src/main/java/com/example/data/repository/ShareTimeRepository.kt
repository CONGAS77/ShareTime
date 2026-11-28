package com.example.data.repository

import com.example.data.local.BlockEntity
import com.example.data.local.BookingEntity
import com.example.data.local.BookingEventEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.ListingEntity
import com.example.data.local.MessageEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.ReportEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.SessionState
import com.example.data.local.ShareTimeDao
import com.example.data.local.ShareTimeDatabase
import com.example.data.local.WalletEntity
import com.example.data.local.WalletTransactionEntity
import com.example.domain.BookingAction
import com.example.domain.BookingStatus
import com.example.domain.DomainValidators
import com.example.domain.ListingType
import com.example.domain.Modality
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ShareTimeRepository(
    private val dao: ShareTimeDao,
    private val sessionPrefs: SessionPreferences
) {
    val sessionFlow: Flow<SessionState> = sessionPrefs.sessionFlow

    suspend fun ensureSeeded() {
        ShareTimeDatabase.seedIfEmpty(dao)
    }

    fun observeAllProfiles(): Flow<List<ProfileEntity>> = dao.observeAllProfiles()
    fun observeProfile(userId: String): Flow<ProfileEntity?> = dao.observeProfile(userId)
    fun observeCategories(): Flow<List<CategoryEntity>> = dao.observeCategories()
    fun observePublishedListings(): Flow<List<ListingEntity>> = dao.observePublishedListings()
    fun observeListing(id: String): Flow<ListingEntity?> = dao.observeListing(id)
    fun observeFavoriteIds(userId: String): Flow<List<String>> = dao.observeFavoriteIds(userId)
    fun observeUserBookings(userId: String): Flow<List<BookingEntity>> = dao.observeUserBookings(userId)
    fun observeAllBookingEvents(): Flow<List<BookingEventEntity>> = dao.observeAllBookingEvents()
    fun observeWalletByUser(userId: String): Flow<WalletEntity?> = dao.observeWalletByUser(userId)
    fun observeWalletTransactions(walletId: String): Flow<List<WalletTransactionEntity>> = dao.observeWalletTransactions(walletId)
    fun observeLedgerEntries(walletId: String): Flow<List<LedgerEntryEntity>> = dao.observeLedgerEntries(walletId)
    fun observeUserConversations(userId: String): Flow<List<ConversationEntity>> = dao.observeUserConversations(userId)
    fun observeConversation(id: String): Flow<ConversationEntity?> = dao.observeConversation(id)
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> = dao.observeMessages(conversationId)
    fun observeReviewsForUser(userId: String): Flow<List<ReviewEntity>> = dao.observeReviewsForUser(userId)
    fun observeAllReviews(): Flow<List<ReviewEntity>> = dao.observeAllReviews()
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>> = dao.observeNotifications(userId)
    fun observeBlockedUserIds(userId: String): Flow<List<String>> = dao.observeBlockedUserIds(userId)

    suspend fun signInWithDemo(): Result<String> {
        ensureSeeded()
        val demo = dao.getProfileById(ShareTimeDatabase.DEMO_USER_ID)
            ?: return Result.failure(IllegalStateException("Demo profile unavailable"))
        sessionPrefs.setSession(demo.id, needsOnboarding = false)
        return Result.success(demo.id)
    }

    suspend fun signInWithEmail(email: String): Result<String> {
        ensureSeeded()
        val clean = email.trim()
        if (clean.isEmpty() || !clean.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        val existing = dao.getProfileByEmail(clean)
            ?: return Result.failure(IllegalArgumentException("No account found for $clean. Create a new account or try the demo profile."))
        sessionPrefs.setSession(existing.id, needsOnboarding = false)
        return Result.success(existing.id)
    }

    suspend fun signUp(
        email: String,
        displayName: String,
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int
    ): Result<String> {
        ensureSeeded()
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (displayName.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Display name must be at least 2 characters."))
        }
        if (!DomainValidators.isAdult(birthYear, birthMonth, birthDay)) {
            return Result.failure(IllegalArgumentException("You must be at least 18 years old to join SHARETIME."))
        }
        if (dao.getProfileByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists."))
        }

        val userId = "user_${UUID.randomUUID().toString().take(8)}"
        val profile = ProfileEntity(
            id = userId,
            email = cleanEmail,
            displayName = displayName.trim(),
            bio = "",
            city = "",
            approxLat = null,
            approxLng = null,
            role = "user",
            isAdultVerified = true
        )
        dao.registerUserWithWelcomeBonus(profile)
        sessionPrefs.setSession(userId, needsOnboarding = true)
        return Result.success(userId)
    }

    suspend fun completeOnboarding(
        userId: String,
        displayName: String,
        city: String,
        bio: String,
        offeredSkills: String,
        wantedSkills: String
    ): Result<Unit> {
        val current = dao.getProfileById(userId)
            ?: return Result.failure(IllegalStateException("Profile not found"))
        dao.updateProfile(
            current.copy(
                displayName = displayName.trim().ifBlank { current.displayName },
                city = city.trim(),
                bio = bio.trim(),
                offeredSkillsCsv = offeredSkills.trim(),
                wantedSkillsCsv = wantedSkills.trim()
            )
        )
        sessionPrefs.markOnboardingComplete()
        return Result.success(Unit)
    }

    suspend fun updateProfileSkillsAndBio(
        userId: String,
        displayName: String,
        city: String,
        bio: String,
        offeredSkillsCsv: String,
        wantedSkillsCsv: String
    ): Result<Unit> {
        val current = dao.getProfileById(userId)
            ?: return Result.failure(IllegalStateException("Profile not found"))
        dao.updateProfile(
            current.copy(
                displayName = displayName.trim().ifBlank { current.displayName },
                city = city.trim(),
                bio = bio.trim(),
                offeredSkillsCsv = offeredSkillsCsv.trim(),
                wantedSkillsCsv = wantedSkillsCsv.trim()
            )
        )
        return Result.success(Unit)
    }

    suspend fun signOut() {
        sessionPrefs.clearSession()
    }

    suspend fun softDeleteAccount(userId: String) {
        dao.softDeleteProfile(userId)
        sessionPrefs.clearSession()
    }

    suspend fun toggleFavorite(userId: String, listingId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(userId, listingId)
        } else {
            dao.addFavorite(FavoriteEntity(userId = userId, listingId = listingId))
        }
    }

    suspend fun publishListing(
        ownerId: String,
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
    ): Result<String> {
        if (title.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Title must be at least 4 characters."))
        }
        if (description.trim().length < 10) {
            return Result.failure(IllegalArgumentException("Please add a short description (at least 10 characters)."))
        }
        if (!DomainValidators.isValidCreditAmount(durationMinutes)) {
            return Result.failure(IllegalArgumentException("Duration must be greater than 0 minutes."))
        }
        val sanitized = if (rawLat != null && rawLng != null) {
            DomainValidators.sanitizeLocationForDisplay(rawLat, rawLng)
        } else {
            null
        }
        val id = "lst_${UUID.randomUUID().toString().take(8)}"
        dao.insertListing(
            ListingEntity(
                id = id,
                ownerId = ownerId,
                categoryId = categoryId,
                title = title.trim(),
                description = description.trim(),
                type = type.name,
                durationMinutes = durationMinutes,
                modality = modality.name,
                status = "PUBLISHED",
                locationLabel = locationLabel.trim().ifBlank { "Community Member" },
                approxLat = sanitized?.first,
                approxLng = sanitized?.second,
                availabilityNote = availabilityNote.trim(),
                imageUri = imageUri
            )
        )
        return Result.success(id)
    }

    suspend fun createBookingRequest(
        listing: ListingEntity,
        currentUserId: String,
        proposedDateMillis: Long,
        notes: String
    ): Result<String> {
        if (listing.ownerId == currentUserId) {
            return Result.failure(IllegalStateException("You cannot book your own listing."))
        }

        // For an OFFER, owner is provider and currentUser is requester.
        // For a REQUEST, currentUser offers to help (provider) and listing owner is requester.
        val isOffer = listing.type == ListingType.OFFER.name
        val requesterId = if (isOffer) currentUserId else listing.ownerId
        val providerId = if (isOffer) listing.ownerId else currentUserId

        if (requesterId == providerId) {
            return Result.failure(IllegalStateException("Requester and provider must be different users."))
        }

        val requesterWallet = dao.getWalletByUser(requesterId)
            ?: return Result.failure(IllegalStateException("Wallet unavailable"))
        if (requesterWallet.balanceAvailable < listing.durationMinutes) {
            return Result.failure(
                IllegalStateException("Insufficient credits: ${listing.durationMinutes} cr needed, ${requesterWallet.balanceAvailable} cr available.")
            )
        }

        val bookingId = "bkg_${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        dao.insertBooking(
            BookingEntity(
                id = bookingId,
                listingId = listing.id,
                requesterId = requesterId,
                providerId = providerId,
                durationMinutes = listing.durationMinutes,
                proposedDateMillis = proposedDateMillis,
                notes = notes.trim(),
                status = BookingStatus.PENDING.name,
                createdAt = now,
                updatedAt = now
            )
        )
        dao.insertBookingEvent(
            BookingEventEntity(
                id = UUID.randomUUID().toString(),
                bookingId = bookingId,
                actorId = currentUserId,
                action = "CREATE",
                fromStatus = "NEW",
                toStatus = BookingStatus.PENDING.name,
                note = notes.trim().ifBlank { "Exchange request submitted" },
                createdAt = now
            )
        )

        val recipientId = listing.ownerId
        dao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = recipientId,
                title = "New Exchange Request",
                body = "New request for \"${listing.title}\" (${listing.durationMinutes} cr).",
                type = "BOOKING",
                referenceId = bookingId,
                createdAt = now
            )
        )

        // Ensure a conversation exists for this exchange
        getOrCreateConversation(
            currentUserId = currentUserId,
            otherUserId = listing.ownerId,
            listingId = listing.id,
            bookingId = bookingId
        )

        return Result.success(bookingId)
    }

    suspend fun transitionBooking(
        bookingId: String,
        actorId: String,
        action: BookingAction,
        counterDurationMinutes: Int? = null,
        counterNotes: String? = null,
        note: String = ""
    ): Result<BookingStatus> {
        return dao.transitionBookingAtomic(
            bookingId = bookingId,
            actorId = actorId,
            action = action,
            counterDurationMinutes = counterDurationMinutes,
            counterNotes = counterNotes,
            note = note
        )
    }

    suspend fun getOrCreateConversation(
        currentUserId: String,
        otherUserId: String,
        listingId: String? = null,
        bookingId: String? = null
    ): String {
        val existing = dao.findConversationBetween(currentUserId, otherUserId)
        if (existing != null) {
            return existing.id
        }
        val convId = "conv_${UUID.randomUUID().toString().take(8)}"
        dao.insertConversation(
            ConversationEntity(
                id = convId,
                listingId = listingId,
                bookingId = bookingId,
                participantAId = currentUserId,
                participantBId = otherUserId,
                lastMessagePreview = "Conversation started",
                lastMessageAt = System.currentTimeMillis()
            )
        )
        return convId
    }

    suspend fun sendMessage(
        conversationId: String,
        senderId: String,
        body: String
    ): Result<Unit> {
        val clean = body.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        val now = System.currentTimeMillis()
        dao.insertMessage(
            MessageEntity(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                senderId = senderId,
                body = clean,
                createdAt = now
            )
        )
        // Update conversation preview
        // Fetch conversation safely
        val convs = dao.findConversationBetween(senderId, senderId) // fallback check via query below not needed; let's handle in DAO or update
        return Result.success(Unit)
    }

    suspend fun sendMessageInConversation(
        conversation: ConversationEntity,
        senderId: String,
        body: String
    ): Result<Unit> {
        val clean = body.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val now = System.currentTimeMillis()
        dao.insertMessage(
            MessageEntity(
                id = UUID.randomUUID().toString(),
                conversationId = conversation.id,
                senderId = senderId,
                body = clean,
                createdAt = now
            )
        )
        dao.insertConversation(
            conversation.copy(
                lastMessagePreview = clean,
                lastMessageAt = now
            )
        )
        val recipientId = if (conversation.participantAId == senderId) conversation.participantBId else conversation.participantAId
        dao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = recipientId,
                title = "New Message",
                body = clean.take(80),
                type = "MESSAGE",
                referenceId = conversation.id,
                createdAt = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun submitReview(
        bookingId: String,
        reviewerId: String,
        revieweeId: String,
        rating: Int,
        punctuality: Int,
        quality: Int,
        comment: String
    ): Result<Unit> {
        return dao.submitReviewAtomic(
            ReviewEntity(
                id = UUID.randomUUID().toString(),
                bookingId = bookingId,
                reviewerId = reviewerId,
                revieweeId = revieweeId,
                rating = rating.coerceIn(1, 5),
                punctuality = punctuality.coerceIn(1, 5),
                quality = quality.coerceIn(1, 5),
                comment = comment.trim()
            )
        )
    }

    suspend fun reportContent(
        reporterId: String,
        targetUserId: String,
        listingId: String?,
        reason: String,
        details: String
    ) {
        dao.insertReport(
            ReportEntity(
                id = UUID.randomUUID().toString(),
                reporterId = reporterId,
                targetUserId = targetUserId,
                listingId = listingId,
                reason = reason,
                details = details.trim()
            )
        )
    }

    suspend fun blockUser(blockerId: String, blockedUserId: String) {
        dao.insertBlock(BlockEntity(blockerId = blockerId, blockedUserId = blockedUserId))
    }

    suspend fun unblockUser(blockerId: String, blockedUserId: String) {
        dao.removeBlock(blockerId = blockerId, blockedUserId = blockedUserId)
    }

    suspend fun markAllNotificationsRead(userId: String) {
        dao.markAllNotificationsRead(userId)
    }
}
