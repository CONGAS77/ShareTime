package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.domain.BookingAction
import com.example.domain.BookingActor
import com.example.domain.BookingStateMachine
import com.example.domain.BookingStatus
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface ShareTimeDao {

    // Profiles
    @Query("SELECT * FROM profiles WHERE isDeleted = 0")
    fun observeAllProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id AND isDeleted = 0")
    fun observeProfile(id: String): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE id = :id AND isDeleted = 0")
    suspend fun getProfileById(id: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE LOWER(email) = LOWER(:email) AND isDeleted = 0 LIMIT 1")
    suspend fun getProfileByEmail(email: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ProfileEntity)

    @Update
    suspend fun updateProfile(profile: ProfileEntity)

    @Query("UPDATE profiles SET isDeleted = 1 WHERE id = :userId")
    suspend fun softDeleteProfile(userId: String)

    // Categories
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    // Listings
    @Query("SELECT * FROM listings WHERE status = 'PUBLISHED' ORDER BY createdAt DESC")
    fun observePublishedListings(): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE id = :id")
    fun observeListing(id: String): Flow<ListingEntity?>

    @Query("SELECT * FROM listings WHERE id = :id")
    suspend fun getListingById(id: String): ListingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListing(listing: ListingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListings(listings: List<ListingEntity>)

    @Query("UPDATE listings SET status = :status WHERE id = :listingId")
    suspend fun updateListingStatus(listingId: String, status: String)

    // Favorites
    @Query("SELECT listingId FROM favorites WHERE userId = :userId")
    fun observeFavoriteIds(userId: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE userId = :userId AND listingId = :listingId")
    suspend fun removeFavorite(userId: String, listingId: String)

    // Bookings & Events
    @Query("SELECT * FROM bookings WHERE requesterId = :userId OR providerId = :userId ORDER BY updatedAt DESC")
    fun observeUserBookings(userId: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :bookingId")
    suspend fun getBookingById(bookingId: String): BookingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: BookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(bookings: List<BookingEntity>)

    @Update
    suspend fun updateBooking(booking: BookingEntity)

    @Query("SELECT * FROM booking_events WHERE bookingId = :bookingId ORDER BY createdAt ASC")
    fun observeBookingEvents(bookingId: String): Flow<List<BookingEventEntity>>

    @Query("SELECT * FROM booking_events ORDER BY createdAt ASC")
    fun observeAllBookingEvents(): Flow<List<BookingEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookingEvent(event: BookingEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookingEvents(events: List<BookingEventEntity>)

    // Wallets, Transactions, Ledger, Credit Reservations
    @Query("SELECT * FROM wallets WHERE userId = :userId LIMIT 1")
    fun observeWalletByUser(userId: String): Flow<WalletEntity?>

    @Query("SELECT * FROM wallets WHERE userId = :userId LIMIT 1")
    suspend fun getWalletByUser(userId: String): WalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: WalletEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallets(wallets: List<WalletEntity>)

    @Update
    suspend fun updateWallet(wallet: WalletEntity)

    @Query("SELECT * FROM wallet_transactions WHERE walletId = :walletId ORDER BY createdAt DESC")
    fun observeWalletTransactions(walletId: String): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getTransactionByIdempotencyKey(key: String): WalletTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWalletTransaction(tx: WalletTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWalletTransactions(txs: List<WalletTransactionEntity>)

    @Query("SELECT * FROM ledger_entries WHERE debitWalletId = :walletId OR creditWalletId = :walletId ORDER BY createdAt DESC")
    fun observeLedgerEntries(walletId: String): Flow<List<LedgerEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntry(entry: LedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntries(entries: List<LedgerEntryEntity>)

    @Query("SELECT * FROM credit_reservations WHERE bookingId = :bookingId LIMIT 1")
    suspend fun getReservationByBooking(bookingId: String): CreditReservationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReservation(res: CreditReservationEntity)

    @Update
    suspend fun updateReservation(res: CreditReservationEntity)

    // Conversations & Messages
    @Query("SELECT * FROM conversations WHERE participantAId = :userId OR participantBId = :userId ORDER BY lastMessageAt DESC")
    fun observeUserConversations(userId: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun observeConversation(id: String): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE ((participantAId = :u1 AND participantBId = :u2) OR (participantAId = :u2 AND participantBId = :u1)) LIMIT 1")
    suspend fun findConversationBetween(u1: String, u2: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversations(conversations: List<ConversationEntity>)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)

    // Reviews
    @Query("SELECT * FROM reviews WHERE revieweeId = :userId ORDER BY createdAt DESC")
    fun observeReviewsForUser(userId: String): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews")
    fun observeAllReviews(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE bookingId = :bookingId AND reviewerId = :reviewerId LIMIT 1")
    suspend fun getReviewByBookingAndReviewer(bookingId: String, reviewerId: String): ReviewEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReview(review: ReviewEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReviews(reviews: List<ReviewEntity>)

    // Notifications
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    // Reports & Blocks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Query("SELECT blockedUserId FROM blocks WHERE blockerId = :userId")
    fun observeBlockedUserIds(userId: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBlock(block: BlockEntity)

    @Query("DELETE FROM blocks WHERE blockerId = :blockerId AND blockedUserId = :blockedUserId")
    suspend fun removeBlock(blockerId: String, blockedUserId: String)

    // Atomic Domain Transactions (mirroring PostgreSQL SECURITY DEFINER functions)

    @Transaction
    suspend fun registerUserWithWelcomeBonus(profile: ProfileEntity) {
        insertProfile(profile)
        val walletId = "wallet_${profile.id}"
        val welcomeKey = "welcome:${profile.id}"
        if (getTransactionByIdempotencyKey(welcomeKey) == null) {
            val wallet = WalletEntity(
                id = walletId,
                userId = profile.id,
                balanceAvailable = 60,
                balanceReserved = 0
            )
            insertWallet(wallet)
            insertWalletTransaction(
                WalletTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    walletId = walletId,
                    bookingId = null,
                    idempotencyKey = welcomeKey,
                    type = "WELCOME_BONUS",
                    amount = 60,
                    description = "Welcome bonus (60 credits = 1 hour)"
                )
            )
            insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = profile.id,
                    title = "Welcome to SHARETIME!",
                    body = "You received 60 welcome credits (1 hour) to start exchanging skills.",
                    type = "WALLET",
                    referenceId = walletId
                )
            )
        }
    }

    @Transaction
    suspend fun transitionBookingAtomic(
        bookingId: String,
        actorId: String,
        action: BookingAction,
        counterDurationMinutes: Int? = null,
        counterNotes: String? = null,
        note: String = ""
    ): Result<BookingStatus> {
        val booking = getBookingById(bookingId)
            ?: return Result.failure(IllegalArgumentException("Booking not found"))

        val actor = when (actorId) {
            booking.providerId -> BookingActor.PROVIDER
            booking.requesterId -> BookingActor.REQUESTER
            else -> return Result.failure(IllegalAccessException("Only booking participants can transition status."))
        }

        val currentStatus = BookingStatus.valueOf(booking.status)
        val validation = BookingStateMachine.validateTransition(currentStatus, action, actor)
        if (!validation.allowed || validation.nextStatus == null) {
            return Result.failure(IllegalStateException(validation.errorMessage ?: "Invalid transition"))
        }

        val nextStatus = validation.nextStatus
        val effectiveDuration = if (action == BookingAction.ACCEPT && currentStatus == BookingStatus.COUNTER_PROPOSED) {
            booking.counterDurationMinutes ?: booking.durationMinutes
        } else {
            booking.durationMinutes
        }

        // Atomic credit reservation on -> ACCEPTED
        if (nextStatus == BookingStatus.ACCEPTED) {
            val reserveKey = "reserve:$bookingId"
            if (getTransactionByIdempotencyKey(reserveKey) == null) {
                val requesterWallet = getWalletByUser(booking.requesterId)
                    ?: return Result.failure(IllegalStateException("Requester wallet not found"))
                if (requesterWallet.balanceAvailable < effectiveDuration) {
                    return Result.failure(IllegalStateException("Requester has insufficient available credits ($effectiveDuration cr needed)."))
                }
                updateWallet(
                    requesterWallet.copy(
                        balanceAvailable = requesterWallet.balanceAvailable - effectiveDuration,
                        balanceReserved = requesterWallet.balanceReserved + effectiveDuration,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                insertWalletTransaction(
                    WalletTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        walletId = requesterWallet.id,
                        bookingId = bookingId,
                        idempotencyKey = reserveKey,
                        type = "RESERVE",
                        amount = effectiveDuration,
                        description = "Reserved $effectiveDuration credits for exchange"
                    )
                )
                insertReservation(
                    CreditReservationEntity(
                        id = UUID.randomUUID().toString(),
                        bookingId = bookingId,
                        walletId = requesterWallet.id,
                        amount = effectiveDuration,
                        status = "RESERVED"
                    )
                )
            }
        }

        // Atomic credit transfer on -> COMPLETED
        if (nextStatus == BookingStatus.COMPLETED) {
            val completeKey = "complete:$bookingId"
            if (getTransactionByIdempotencyKey(completeKey) == null) {
                val reservation = getReservationByBooking(bookingId)
                val amount = reservation?.amount ?: effectiveDuration
                val requesterWallet = getWalletByUser(booking.requesterId)
                    ?: return Result.failure(IllegalStateException("Requester wallet missing"))
                val providerWallet = getWalletByUser(booking.providerId)
                    ?: return Result.failure(IllegalStateException("Provider wallet missing"))

                if (requesterWallet.balanceReserved < amount) {
                    return Result.failure(IllegalStateException("Reserved balance mismatch"))
                }

                updateWallet(
                    requesterWallet.copy(
                        balanceReserved = requesterWallet.balanceReserved - amount,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                updateWallet(
                    providerWallet.copy(
                        balanceAvailable = providerWallet.balanceAvailable + amount,
                        updatedAt = System.currentTimeMillis()
                    )
                )

                insertWalletTransaction(
                    WalletTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        walletId = requesterWallet.id,
                        bookingId = bookingId,
                        idempotencyKey = completeKey,
                        type = "DEBIT",
                        amount = -amount,
                        description = "Paid $amount credits on exchange completion"
                    )
                )
                insertWalletTransaction(
                    WalletTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        walletId = providerWallet.id,
                        bookingId = bookingId,
                        idempotencyKey = "credit:$bookingId",
                        type = "CREDIT",
                        amount = amount,
                        description = "Earned $amount credits from exchange"
                    )
                )
                insertLedgerEntry(
                    LedgerEntryEntity(
                        id = UUID.randomUUID().toString(),
                        debitWalletId = requesterWallet.id,
                        creditWalletId = providerWallet.id,
                        bookingId = bookingId,
                        amount = amount,
                        description = "Exchange settlement ($amount min)"
                    )
                )
                if (reservation != null) {
                    updateReservation(reservation.copy(status = "SETTLED", updatedAt = System.currentTimeMillis()))
                }

                // Update exchange counters
                val hours = amount / 60.0
                getProfileById(booking.providerId)?.let { prov ->
                    updateProfile(
                        prov.copy(
                            exchangesGiven = prov.exchangesGiven + 1,
                            hoursGiven = prov.hoursGiven + hours
                        )
                    )
                }
                getProfileById(booking.requesterId)?.let { req ->
                    updateProfile(
                        req.copy(
                            exchangesReceived = req.exchangesReceived + 1,
                            hoursReceived = req.hoursReceived + hours
                        )
                    )
                }
            }
        }

        // Atomic refund on -> CANCELLED if credits are reserved
        if (nextStatus == BookingStatus.CANCELLED) {
            val reservation = getReservationByBooking(bookingId)
            val refundKey = "refund:$bookingId"
            if (reservation != null && reservation.status == "RESERVED" && getTransactionByIdempotencyKey(refundKey) == null) {
                val requesterWallet = getWalletByUser(booking.requesterId)
                if (requesterWallet != null && requesterWallet.balanceReserved >= reservation.amount) {
                    updateWallet(
                        requesterWallet.copy(
                            balanceAvailable = requesterWallet.balanceAvailable + reservation.amount,
                            balanceReserved = requesterWallet.balanceReserved - reservation.amount,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    insertWalletTransaction(
                        WalletTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            walletId = requesterWallet.id,
                            bookingId = bookingId,
                            idempotencyKey = refundKey,
                            type = "REFUND",
                            amount = reservation.amount,
                            description = "Refunded ${reservation.amount} reserved credits"
                        )
                    )
                    updateReservation(reservation.copy(status = "REFUNDED", updatedAt = System.currentTimeMillis()))
                }
            }
        }

        val updatedBooking = booking.copy(
            durationMinutes = effectiveDuration,
            status = nextStatus.name,
            counterDurationMinutes = if (action == BookingAction.COUNTER) counterDurationMinutes else booking.counterDurationMinutes,
            counterNotes = if (action == BookingAction.COUNTER) counterNotes else booking.counterNotes,
            updatedAt = System.currentTimeMillis()
        )
        updateBooking(updatedBooking)

        insertBookingEvent(
            BookingEventEntity(
                id = UUID.randomUUID().toString(),
                bookingId = bookingId,
                actorId = actorId,
                action = action.name,
                fromStatus = currentStatus.name,
                toStatus = nextStatus.name,
                note = note.ifBlank { "${action.label} → ${nextStatus.label}" }
            )
        )

        val recipientId = if (actorId == booking.providerId) booking.requesterId else booking.providerId
        insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = recipientId,
                title = "Exchange ${nextStatus.label}",
                body = "Booking status updated to ${nextStatus.label}.",
                type = "BOOKING",
                referenceId = bookingId
            )
        )

        return Result.success(nextStatus)
    }

    @Transaction
    suspend fun submitReviewAtomic(review: ReviewEntity): Result<Unit> {
        if (getReviewByBookingAndReviewer(review.bookingId, review.reviewerId) != null) {
            return Result.failure(IllegalStateException("You have already reviewed this exchange."))
        }
        insertReview(review)
        val reviewee = getProfileById(review.revieweeId)
        if (reviewee != null) {
            val newTotal = reviewee.totalReviews + 1
            val newAvg = ((reviewee.avgRating * reviewee.totalReviews) + review.rating) / newTotal
            updateProfile(
                reviewee.copy(
                    avgRating = kotlin.math.round(newAvg * 10.0) / 10.0,
                    totalReviews = newTotal
                )
            )
        }
        insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = review.revieweeId,
                title = "New ${review.rating}★ Review",
                body = review.comment.ifBlank { "Someone reviewed your recent exchange." },
                type = "REVIEW",
                referenceId = review.bookingId
            )
        )
        return Result.success(Unit)
    }
}
