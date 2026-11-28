package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookingEntity
import com.example.data.local.BookingEventEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.ListingEntity
import com.example.data.local.MessageEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.SessionState
import com.example.data.local.WalletEntity
import com.example.data.local.WalletTransactionEntity
import com.example.data.repository.ShareTimeRepository
import com.example.domain.BookingAction
import com.example.domain.ListingType
import com.example.domain.MatchResult
import com.example.domain.Modality
import com.example.domain.SmartMatchingEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EnrichedListing(
    val listing: ListingEntity,
    val owner: ProfileEntity?,
    val category: CategoryEntity?,
    val match: MatchResult,
    val isFavorite: Boolean
)

data class ExploreFilterState(
    val query: String = "",
    val typeFilter: ListingType? = null,
    val categoryId: String? = null,
    val modality: Modality? = null,
    val favoritesOnly: Boolean = false
)

data class ShareTimeUiState(
    val session: SessionState = SessionState(),
    val currentUser: ProfileEntity? = null,
    val wallet: WalletEntity? = null,
    val walletTransactions: List<WalletTransactionEntity> = emptyList(),
    val ledgerEntries: List<LedgerEntryEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val profilesById: Map<String, ProfileEntity> = emptyMap(),
    val listings: List<EnrichedListing> = emptyList(),
    val filteredListings: List<EnrichedListing> = emptyList(),
    val exploreFilter: ExploreFilterState = ExploreFilterState(),
    val bookings: List<BookingEntity> = emptyList(),
    val bookingEventsByBookingId: Map<String, List<BookingEventEntity>> = emptyMap(),
    val reviews: List<ReviewEntity> = emptyList(),
    val conversations: List<ConversationEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val blockedUserIds: Set<String> = emptySet()
) {
    val unreadNotificationsCount: Int
        get() = notifications.count { !it.isRead }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ShareTimeViewModel(
    private val repository: ShareTimeRepository
) : ViewModel() {

    private val _exploreFilter = MutableStateFlow(ExploreFilterState())
    val exploreFilter: StateFlow<ExploreFilterState> = _exploreFilter.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val userScopedFlow: Flow<UserScopedBundle> = repository.sessionFlow.flatMapLatest { session ->
        val uid = session.currentUserId
        if (uid == null) {
            flowOf(UserScopedBundle(session = session))
        } else {
            val userProfileFlow = repository.observeProfile(uid)
            val walletFlow = repository.observeWalletByUser(uid)
            val walletTxsFlow = walletFlow.flatMapLatest { wallet ->
                if (wallet == null) flowOf(emptyList()) else repository.observeWalletTransactions(wallet.id)
            }
            val ledgerFlow = walletFlow.flatMapLatest { wallet ->
                if (wallet == null) flowOf(emptyList()) else repository.observeLedgerEntries(wallet.id)
            }

            combine(
                userProfileFlow,
                walletFlow,
                walletTxsFlow,
                ledgerFlow,
                repository.observeFavoriteIds(uid),
                repository.observeUserBookings(uid),
                repository.observeUserConversations(uid),
                repository.observeNotifications(uid),
                repository.observeBlockedUserIds(uid)
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                UserScopedBundle(
                    session = session,
                    currentUser = values[0] as ProfileEntity?,
                    wallet = values[1] as WalletEntity?,
                    walletTransactions = values[2] as List<WalletTransactionEntity>,
                    ledgerEntries = values[3] as List<LedgerEntryEntity>,
                    favoriteIds = (values[4] as List<String>).toSet(),
                    bookings = values[5] as List<BookingEntity>,
                    conversations = values[6] as List<ConversationEntity>,
                    notifications = values[7] as List<NotificationEntity>,
                    blockedUserIds = (values[8] as List<String>).toSet()
                )
            }
        }
    }

    val uiState: StateFlow<ShareTimeUiState> = combine(
        userScopedFlow,
        repository.observeAllProfiles(),
        repository.observeCategories(),
        repository.observePublishedListings(),
        repository.observeAllBookingEvents(),
        repository.observeAllReviews(),
        _exploreFilter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val bundle = values[0] as UserScopedBundle
        val allProfiles = values[1] as List<ProfileEntity>
        val categories = values[2] as List<CategoryEntity>
        val rawListings = values[3] as List<ListingEntity>
        val allEvents = values[4] as List<BookingEventEntity>
        val reviews = values[5] as List<ReviewEntity>
        val filter = values[6] as ExploreFilterState

        val profileMap = allProfiles.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }

        val me = bundle.currentUser
        val wantedList = me?.wantedSkillsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        val offeredList = me?.offeredSkillsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

        val enriched = rawListings
            .filter { it.ownerId !in bundle.blockedUserIds }
            .map { listing ->
                val owner = profileMap[listing.ownerId]
                val category = categoryMap[listing.categoryId]
                val listingType = runCatching { ListingType.valueOf(listing.type) }.getOrDefault(ListingType.OFFER)
                val modality = runCatching { Modality.valueOf(listing.modality) }.getOrDefault(Modality.IN_PERSON)

                val match = SmartMatchingEngine.scoreListing(
                    listingTitle = listing.title,
                    listingDescription = listing.description,
                    listingCategoryName = category?.name.orEmpty(),
                    listingType = listingType,
                    listingModality = modality,
                    listingCity = owner?.city ?: listing.locationLabel,
                    listingLat = listing.approxLat,
                    listingLng = listing.approxLng,
                    providerRating = owner?.avgRating ?: 4.5,
                    providerExchangesGiven = owner?.exchangesGiven ?: 0,
                    userWantedSkills = wantedList,
                    userOfferedSkills = offeredList,
                    userCity = me?.city.orEmpty(),
                    userLat = me?.approxLat,
                    userLng = me?.approxLng
                )

                EnrichedListing(
                    listing = listing,
                    owner = owner,
                    category = category,
                    match = match,
                    isFavorite = listing.id in bundle.favoriteIds
                )
            }

        val filtered = enriched.filter { item ->
            val q = filter.query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                item.listing.title.lowercase().contains(q) ||
                item.listing.description.lowercase().contains(q) ||
                item.listing.locationLabel.lowercase().contains(q) ||
                (item.owner?.displayName?.lowercase()?.contains(q) == true) ||
                (item.category?.name?.lowercase()?.contains(q) == true)

            val matchesType = filter.typeFilter == null || item.listing.type == filter.typeFilter.name
            val matchesCat = filter.categoryId == null || item.listing.categoryId == filter.categoryId
            val matchesModality = filter.modality == null || item.listing.modality == filter.modality.name
            val matchesFav = !filter.favoritesOnly || item.isFavorite

            matchesQuery && matchesType && matchesCat && matchesModality && matchesFav
        }.sortedByDescending { it.match.score }

        ShareTimeUiState(
            session = bundle.session,
            currentUser = bundle.currentUser,
            wallet = bundle.wallet,
            walletTransactions = bundle.walletTransactions,
            ledgerEntries = bundle.ledgerEntries,
            categories = categories,
            profilesById = profileMap,
            listings = enriched,
            filteredListings = filtered,
            exploreFilter = filter,
            bookings = bundle.bookings,
            bookingEventsByBookingId = allEvents.groupBy { it.bookingId },
            reviews = reviews,
            conversations = bundle.conversations,
            notifications = bundle.notifications,
            blockedUserIds = bundle.blockedUserIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShareTimeUiState()
    )

    fun observeConversation(conversationId: String): Flow<ConversationEntity?> =
        repository.observeConversation(conversationId)

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        repository.observeMessages(conversationId)

    fun observeReviewsForUser(userId: String): Flow<List<ReviewEntity>> =
        repository.observeReviewsForUser(userId)

    // Filter updates
    fun updateSearchQuery(query: String) {
        _exploreFilter.value = _exploreFilter.value.copy(query = query)
    }

    fun updateTypeFilter(type: ListingType?) {
        _exploreFilter.value = _exploreFilter.value.copy(typeFilter = type)
    }

    fun updateCategoryFilter(categoryId: String?) {
        _exploreFilter.value = _exploreFilter.value.copy(categoryId = categoryId)
    }

    fun updateModalityFilter(modality: Modality?) {
        _exploreFilter.value = _exploreFilter.value.copy(modality = modality)
    }

    fun toggleFavoritesFilter() {
        _exploreFilter.value = _exploreFilter.value.copy(favoritesOnly = !_exploreFilter.value.favoritesOnly)
    }

    fun clearFilters() {
        _exploreFilter.value = ExploreFilterState()
    }

    // Auth & Onboarding
    fun signInWithDemo() {
        viewModelScope.launch {
            repository.signInWithDemo().onFailure { emitFeedback(it.message ?: "Demo sign-in failed") }
        }
    }

    fun signInWithEmail(email: String) {
        viewModelScope.launch {
            repository.signInWithEmail(email).onFailure { emitFeedback(it.message ?: "Sign-in failed") }
        }
    }

    fun signUp(
        email: String,
        displayName: String,
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int
    ) {
        viewModelScope.launch {
            repository.signUp(email, displayName, birthYear, birthMonth, birthDay)
                .onSuccess { emitFeedback("Account created! 60 welcome credits added.") }
                .onFailure { emitFeedback(it.message ?: "Sign-up failed") }
        }
    }

    fun completeOnboarding(
        displayName: String,
        city: String,
        bio: String,
        offeredSkills: String,
        wantedSkills: String
    ) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.completeOnboarding(uid, displayName, city, bio, offeredSkills, wantedSkills)
                .onFailure { emitFeedback(it.message ?: "Could not save profile") }
        }
    }

    fun updateProfile(
        displayName: String,
        city: String,
        bio: String,
        offeredSkills: String,
        wantedSkills: String
    ) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.updateProfileSkillsAndBio(uid, displayName, city, bio, offeredSkills, wantedSkills)
                .onSuccess { emitFeedback("Profile updated") }
                .onFailure { emitFeedback(it.message ?: "Update failed") }
        }
    }

    fun signOut() {
        viewModelScope.launch { repository.signOut() }
    }

    fun softDeleteAccount() {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.softDeleteAccount(uid)
            emitFeedback("Account deactivated per privacy request.")
        }
    }

    // Listings & Favorites
    fun toggleFavorite(listingId: String, currentlyFavorite: Boolean) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.toggleFavorite(uid, listingId, currentlyFavorite)
        }
    }

    fun publishListing(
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
        imageUri: String?,
        onPublished: (String) -> Unit
    ) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.publishListing(
                ownerId = uid,
                categoryId = categoryId,
                title = title,
                description = description,
                type = type,
                durationMinutes = durationMinutes,
                modality = modality,
                locationLabel = locationLabel,
                rawLat = rawLat,
                rawLng = rawLng,
                availabilityNote = availabilityNote,
                imageUri = imageUri
            ).onSuccess { id ->
                emitFeedback("Listing published!")
                onPublished(id)
            }.onFailure {
                emitFeedback(it.message ?: "Could not publish listing")
            }
        }
    }

    // Bookings
    fun createBookingRequest(
        listing: ListingEntity,
        proposedDateMillis: Long,
        notes: String,
        onCreated: () -> Unit
    ) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.createBookingRequest(listing, uid, proposedDateMillis, notes)
                .onSuccess {
                    emitFeedback("Exchange request sent!")
                    onCreated()
                }
                .onFailure {
                    emitFeedback(it.message ?: "Unable to request exchange")
                }
        }
    }

    fun transitionBooking(
        bookingId: String,
        action: BookingAction,
        counterDurationMinutes: Int? = null,
        counterNotes: String? = null,
        note: String = ""
    ) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.transitionBooking(
                bookingId = bookingId,
                actorId = uid,
                action = action,
                counterDurationMinutes = counterDurationMinutes,
                counterNotes = counterNotes,
                note = note
            ).onSuccess { newStatus ->
                emitFeedback("Exchange updated: ${newStatus.label}")
            }.onFailure {
                emitFeedback(it.message ?: "Action failed")
            }
        }
    }

    // Messaging
    fun openOrCreateConversation(
        otherUserId: String,
        listingId: String? = null,
        bookingId: String? = null,
        onReady: (String) -> Unit
    ) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            val convId = repository.getOrCreateConversation(uid, otherUserId, listingId, bookingId)
            onReady(convId)
        }
    }

    fun sendMessage(conversation: ConversationEntity, body: String) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.sendMessageInConversation(conversation, uid, body)
                .onFailure { emitFeedback(it.message ?: "Message not sent") }
        }
    }

    // Reviews, Notifications & Safety
    fun submitReview(
        bookingId: String,
        revieweeId: String,
        rating: Int,
        punctuality: Int,
        quality: Int,
        comment: String
    ) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.submitReview(bookingId, uid, revieweeId, rating, punctuality, quality, comment)
                .onSuccess { emitFeedback("Review submitted. Thank you!") }
                .onFailure { emitFeedback(it.message ?: "Could not submit review") }
        }
    }

    fun markAllNotificationsRead() {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch { repository.markAllNotificationsRead(uid) }
    }

    fun reportListingOrUser(targetUserId: String, listingId: String?, reason: String, details: String) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.reportContent(uid, targetUserId, listingId, reason, details)
            emitFeedback("Report submitted for review.")
        }
    }

    fun blockUser(targetUserId: String) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.blockUser(uid, targetUserId)
            emitFeedback("User blocked. Their listings are hidden.")
        }
    }

    fun unblockUser(targetUserId: String) {
        val uid = uiState.value.session.currentUserId ?: return
        viewModelScope.launch {
            repository.unblockUser(uid, targetUserId)
            emitFeedback("User unblocked.")
        }
    }

    private fun emitFeedback(message: String) {
        _feedback.tryEmit(message)
    }

    private data class UserScopedBundle(
        val session: SessionState = SessionState(),
        val currentUser: ProfileEntity? = null,
        val wallet: WalletEntity? = null,
        val walletTransactions: List<WalletTransactionEntity> = emptyList(),
        val ledgerEntries: List<LedgerEntryEntity> = emptyList(),
        val favoriteIds: Set<String> = emptySet(),
        val bookings: List<BookingEntity> = emptyList(),
        val conversations: List<ConversationEntity> = emptyList(),
        val notifications: List<NotificationEntity> = emptyList(),
        val blockedUserIds: Set<String> = emptySet()
    )

    class Factory(private val repository: ShareTimeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShareTimeViewModel(repository) as T
        }
    }
}
