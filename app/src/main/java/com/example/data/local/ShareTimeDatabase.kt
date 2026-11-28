package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.BookingStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ProfileEntity::class,
        CategoryEntity::class,
        ListingEntity::class,
        FavoriteEntity::class,
        BookingEntity::class,
        BookingEventEntity::class,
        WalletEntity::class,
        WalletTransactionEntity::class,
        LedgerEntryEntity::class,
        CreditReservationEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        ReviewEntity::class,
        NotificationEntity::class,
        ReportEntity::class,
        BlockEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ShareTimeDatabase : RoomDatabase() {
    abstract fun shareTimeDao(): ShareTimeDao

    companion object {
        @Volatile
        private var INSTANCE: ShareTimeDatabase? = null

        const val DEMO_USER_ID = "user_maya"

        fun getInstance(context: Context): ShareTimeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): ShareTimeDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                ShareTimeDatabase::class.java,
                "sharetime.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialData(getInstance(context).shareTimeDao())
                        }
                    }
                })
                .build()
        }

        suspend fun seedIfEmpty(dao: ShareTimeDao) {
            if (dao.getProfileById(DEMO_USER_ID) == null) {
                seedInitialData(dao)
            }
        }

        private suspend fun seedInitialData(dao: ShareTimeDao) {
            val now = System.currentTimeMillis()
            val hour = 3_600_000L
            val day = 24 * hour

            // 11 Categories matching DATABASE.md
            val categories = listOf(
                CategoryEntity("cat_tech", "Tech & Coding", "tech-coding", "code", "#5541C8"),
                CategoryEntity("cat_lang", "Languages", "languages", "translate", "#0EA5E9"),
                CategoryEntity("cat_music", "Music & Arts", "music-arts", "music", "#EC4899"),
                CategoryEntity("cat_diy", "Home & DIY", "home-diy", "build", "#F59E0B"),
                CategoryEntity("cat_cook", "Cooking & Baking", "cooking-baking", "restaurant", "#FF6B4A"),
                CategoryEntity("cat_fit", "Fitness & Wellness", "fitness-wellness", "fitness", "#10B981"),
                CategoryEntity("cat_tutor", "Tutoring", "tutoring", "school", "#6366F1"),
                CategoryEntity("cat_design", "Design & Photo", "design-photo", "palette", "#8B5CF6"),
                CategoryEntity("cat_garden", "Gardening", "gardening", "eco", "#22C55E"),
                CategoryEntity("cat_career", "Career & Finance", "career-finance", "work", "#14B8A6"),
                CategoryEntity("cat_pets", "Pet & Home Care", "pet-care", "pets", "#F97316")
            )
            dao.insertCategories(categories)

            // Community Profiles (Privacy-rounded ~1km coords)
            val profiles = listOf(
                ProfileEntity(
                    id = DEMO_USER_ID,
                    email = "maya.lin@sharetime.app",
                    displayName = "Maya Lin",
                    bio = "UX designer & amateur sourdough baker. Happy to trade Figma reviews or baking tips for guitar lessons and bike repairs.",
                    city = "Portland",
                    approxLat = 45.52,
                    approxLng = -122.68,
                    avgRating = 4.9,
                    totalReviews = 14,
                    exchangesGiven = 9,
                    exchangesReceived = 7,
                    hoursGiven = 8.5,
                    hoursReceived = 6.5,
                    offeredSkillsCsv = "UX Design, Figma, Sourdough Baking, Photography",
                    wantedSkillsCsv = "Guitar, Spanish, Bike Repair, Yoga",
                    createdAt = now - 30 * day
                ),
                ProfileEntity(
                    id = "user_lucas",
                    email = "lucas.moreau@sharetime.app",
                    displayName = "Lucas Moreau",
                    bio = "Acoustic guitarist & French native speaker. Looking for Python coaching and indoor plant advice.",
                    city = "Portland",
                    approxLat = 45.53,
                    approxLng = -122.66,
                    avgRating = 4.8,
                    totalReviews = 11,
                    exchangesGiven = 8,
                    exchangesReceived = 5,
                    hoursGiven = 7.0,
                    hoursReceived = 4.5,
                    offeredSkillsCsv = "Guitar, French Conversation, Music Theory",
                    wantedSkillsCsv = "Python, UX Design, Gardening",
                    createdAt = now - 25 * day
                ),
                ProfileEntity(
                    id = "user_elena",
                    email = "elena.vance@sharetime.app",
                    displayName = "Elena Vance",
                    bio = "Full-stack Kotlin & Python engineer. Love helping newcomers build projects and review resumes.",
                    city = "Seattle",
                    approxLat = 47.61,
                    approxLng = -122.33,
                    avgRating = 5.0,
                    totalReviews = 19,
                    exchangesGiven = 15,
                    exchangesReceived = 10,
                    hoursGiven = 14.0,
                    hoursReceived = 9.0,
                    offeredSkillsCsv = "Kotlin, Python, Career Mentoring, Resume Review",
                    wantedSkillsCsv = "Sourdough Baking, Portrait Photography",
                    createdAt = now - 40 * day
                ),
                ProfileEntity(
                    id = "user_omar",
                    email = "omar.haddad@sharetime.app",
                    displayName = "Omar Haddad",
                    bio = "Weekend carpenter & urban bike mechanic. Always happy to fix brakes or mount shelves.",
                    city = "Portland",
                    approxLat = 45.51,
                    approxLng = -122.65,
                    avgRating = 4.9,
                    totalReviews = 16,
                    exchangesGiven = 12,
                    exchangesReceived = 6,
                    hoursGiven = 10.5,
                    hoursReceived = 5.0,
                    offeredSkillsCsv = "Bike Repair, Woodworking, Home DIY, Arabic",
                    wantedSkillsCsv = "Cooking, Spanish, Logo Design",
                    createdAt = now - 20 * day
                ),
                ProfileEntity(
                    id = "user_chloe",
                    email = "chloe.bennett@sharetime.app",
                    displayName = "Chloe Bennett",
                    bio = "Certified yoga instructor and bilingual Spanish tutor. Let's swap movement or language sessions!",
                    city = "Portland",
                    approxLat = 45.52,
                    approxLng = -122.69,
                    avgRating = 4.7,
                    totalReviews = 9,
                    exchangesGiven = 7,
                    exchangesReceived = 6,
                    hoursGiven = 6.0,
                    hoursReceived = 5.5,
                    offeredSkillsCsv = "Yoga, Spanish, Mindfulness",
                    wantedSkillsCsv = "Figma, Photography, Cat Sitting",
                    createdAt = now - 15 * day
                )
            )
            profiles.forEach { dao.insertProfile(it) }

            // Wallets
            val wallets = listOf(
                WalletEntity("wallet_$DEMO_USER_ID", DEMO_USER_ID, balanceAvailable = 135, balanceReserved = 45, updatedAt = now),
                WalletEntity("wallet_user_lucas", "user_lucas", balanceAvailable = 120, balanceReserved = 0, updatedAt = now),
                WalletEntity("wallet_user_elena", "user_elena", balanceAvailable = 210, balanceReserved = 0, updatedAt = now),
                WalletEntity("wallet_user_omar", "user_omar", balanceAvailable = 180, balanceReserved = 0, updatedAt = now),
                WalletEntity("wallet_user_chloe", "user_chloe", balanceAvailable = 95, balanceReserved = 0, updatedAt = now)
            )
            dao.insertWallets(wallets)

            // Listings (Offers & Requests)
            val listings = listOf(
                ListingEntity(
                    id = "lst_guitar",
                    ownerId = "user_lucas",
                    categoryId = "cat_music",
                    title = "Beginner & Intermediate Acoustic Guitar",
                    description = "Learn fingerpicking, chord transitions, and your favorite songs in a relaxed 45-minute 1-on-1 session. Extra acoustic guitar available if in person.",
                    type = "OFFER",
                    durationMinutes = 45,
                    modality = "HYBRID",
                    locationLabel = "Pearl District, Portland",
                    approxLat = 45.53,
                    approxLng = -122.68,
                    availabilityNote = "Weekdays after 5:30 PM & Saturday mornings",
                    createdAt = now - 2 * day
                ),
                ListingEntity(
                    id = "lst_bike",
                    ownerId = "user_omar",
                    categoryId = "cat_diy",
                    title = "Bike Tune-Up, Brake & Gear Adjustment",
                    description = "Keep your commuter bike rolling smoothly! I will true your brakes, index shifting, lube drivetrain, and inspect tires.",
                    type = "OFFER",
                    durationMinutes = 45,
                    modality = "IN_PERSON",
                    locationLabel = "Buckman, Portland",
                    approxLat = 45.51,
                    approxLng = -122.65,
                    availabilityNote = "Weekends 10 AM – 4 PM",
                    createdAt = now - 3 * day
                ),
                ListingEntity(
                    id = "lst_spanish",
                    ownerId = "user_chloe",
                    categoryId = "cat_lang",
                    title = "Conversational Spanish & Travel Prep",
                    description = "Practice natural everyday Spanish over tea or video call. Tailored to your comfort level with gentle pronunciation feedback.",
                    type = "OFFER",
                    durationMinutes = 30,
                    modality = "HYBRID",
                    locationLabel = "Nob Hill, Portland",
                    approxLat = 45.53,
                    approxLng = -122.69,
                    availabilityNote = "Tue/Thu evenings",
                    createdAt = now - 1 * day
                ),
                ListingEntity(
                    id = "lst_kotlin",
                    ownerId = "user_elena",
                    categoryId = "cat_tech",
                    title = "Kotlin, Android Compose & Code Architecture",
                    description = "Stuck on Jetpack Compose state, Room queries, or interview prep? Let's pair-program for 60 minutes.",
                    type = "OFFER",
                    durationMinutes = 60,
                    modality = "REMOTE",
                    locationLabel = "Capitol Hill, Seattle (Remote)",
                    approxLat = 47.62,
                    approxLng = -122.32,
                    availabilityNote = "Mon–Thu evenings",
                    createdAt = now - 4 * day
                ),
                ListingEntity(
                    id = "lst_yoga",
                    ownerId = "user_chloe",
                    categoryId = "cat_fit",
                    title = "Desk-Worker Mobility & Vinyasa Flow",
                    description = "45-minute restorative flow targeting neck, shoulders, and lower back tension.",
                    type = "OFFER",
                    durationMinutes = 45,
                    modality = "HYBRID",
                    locationLabel = "Nob Hill, Portland",
                    approxLat = 45.53,
                    approxLng = -122.69,
                    availabilityNote = "Mornings 7:30 AM or Sun afternoon",
                    createdAt = now - 5 * day
                ),
                ListingEntity(
                    id = "lst_sourdough",
                    ownerId = DEMO_USER_ID,
                    categoryId = "cat_cook",
                    title = "Sourdough Starter & Crusty Loaf Workshop",
                    description = "Learn hydration ratios, stretch-and-folds, and take home an active 5-year starter jar!",
                    type = "OFFER",
                    durationMinutes = 60,
                    modality = "IN_PERSON",
                    locationLabel = "Downtown, Portland",
                    approxLat = 45.52,
                    approxLng = -122.68,
                    availabilityNote = "Sunday mornings",
                    createdAt = now - 6 * day
                ),
                ListingEntity(
                    id = "lst_req_logo",
                    ownerId = "user_omar",
                    categoryId = "cat_design",
                    title = "Need Clean Vector Logo for Community Workshop",
                    description = "Looking for a designer to sketch and refine a simple geometric badge for our neighborhood repair cafe.",
                    type = "REQUEST",
                    durationMinutes = 60,
                    modality = "REMOTE",
                    locationLabel = "Buckman, Portland",
                    approxLat = 45.51,
                    approxLng = -122.65,
                    availabilityNote = "Flexible this week",
                    createdAt = now - 18 * hour
                ),
                ListingEntity(
                    id = "lst_req_garden",
                    ownerId = "user_lucas",
                    categoryId = "cat_garden",
                    title = "Balcony Herb & Tomato Setup Help",
                    description = "Need advice on soil mix, watering rhythm, and pruning for a sunny west-facing balcony.",
                    type = "REQUEST",
                    durationMinutes = 30,
                    modality = "IN_PERSON",
                    locationLabel = "Pearl District, Portland",
                    approxLat = 45.53,
                    approxLng = -122.68,
                    availabilityNote = "Saturday afternoon",
                    createdAt = now - 12 * hour
                )
            )
            dao.insertListings(listings)

            // Bookings showcasing different lifecycle stages
            val bookings = listOf(
                BookingEntity(
                    id = "bkg_active_bike",
                    listingId = "lst_bike",
                    requesterId = DEMO_USER_ID,
                    providerId = "user_omar",
                    durationMinutes = 45,
                    proposedDateMillis = now + 2 * day,
                    notes = "Front brake rubs slightly and rear derailleur skips in 4th gear.",
                    status = BookingStatus.CONFIRMED.name,
                    createdAt = now - day,
                    updatedAt = now - 6 * hour
                ),
                BookingEntity(
                    id = "bkg_pending_sourdough",
                    listingId = "lst_sourdough",
                    requesterId = "user_elena",
                    providerId = DEMO_USER_ID,
                    durationMinutes = 60,
                    proposedDateMillis = now + 4 * day,
                    notes = "Visiting Portland this Sunday! Would love to learn sourdough basics.",
                    status = BookingStatus.PENDING.name,
                    createdAt = now - 4 * hour,
                    updatedAt = now - 4 * hour
                ),
                BookingEntity(
                    id = "bkg_completed_spanish",
                    listingId = "lst_spanish",
                    requesterId = DEMO_USER_ID,
                    providerId = "user_chloe",
                    durationMinutes = 30,
                    proposedDateMillis = now - 5 * day,
                    notes = "Preparing for a 10-day trip to Oaxaca.",
                    status = BookingStatus.COMPLETED.name,
                    createdAt = now - 7 * day,
                    updatedAt = now - 5 * day
                )
            )
            dao.insertBookings(bookings)

            dao.insertBookingEvents(
                listOf(
                    BookingEventEntity("evt_1", "bkg_active_bike", DEMO_USER_ID, "CREATE", "NEW", "PENDING", "Requested bike tune-up", now - day),
                    BookingEventEntity("evt_2", "bkg_active_bike", "user_omar", "ACCEPT", "PENDING", "ACCEPTED", "Accepted & reserved 45 credits", now - 18 * hour),
                    BookingEventEntity("evt_3", "bkg_active_bike", DEMO_USER_ID, "CONFIRM", "ACCEPTED", "CONFIRMED", "Confirmed Saturday 11:00 AM", now - 6 * hour),
                    BookingEventEntity("evt_4", "bkg_pending_sourdough", "user_elena", "CREATE", "NEW", "PENDING", "Requested sourdough workshop", now - 4 * hour),
                    BookingEventEntity("evt_5", "bkg_completed_spanish", DEMO_USER_ID, "COMPLETE_REQUESTER", "AWAITING_CONFIRMATION", "COMPLETED", "30 credits transferred to Chloe", now - 5 * day)
                )
            )

            dao.insertReservation(
                CreditReservationEntity(
                    id = "res_active_bike",
                    bookingId = "bkg_active_bike",
                    walletId = "wallet_$DEMO_USER_ID",
                    amount = 45,
                    status = "RESERVED",
                    createdAt = now - 18 * hour,
                    updatedAt = now - 18 * hour
                )
            )

            // Wallet transactions & Double-entry ledger
            dao.insertWalletTransactions(
                listOf(
                    WalletTransactionEntity("tx_welcome", "wallet_$DEMO_USER_ID", null, "welcome:$DEMO_USER_ID", "WELCOME_BONUS", 60, "Welcome bonus (60 credits = 1 hour)", now - 30 * day),
                    WalletTransactionEntity("tx_earn_figma", "wallet_$DEMO_USER_ID", null, "seed:figma_1", "CREDIT", 150, "Earned 150 credits for Figma Portfolio Critique", now - 10 * day),
                    WalletTransactionEntity("tx_spend_spanish", "wallet_$DEMO_USER_ID", "bkg_completed_spanish", "complete:bkg_completed_spanish", "DEBIT", -30, "Paid 30 credits for Spanish Conversation", now - 5 * day),
                    WalletTransactionEntity("tx_reserve_bike", "wallet_$DEMO_USER_ID", "bkg_active_bike", "reserve:bkg_active_bike", "RESERVE", 45, "Reserved 45 credits for Bike Tune-Up", now - 18 * hour)
                )
            )

            dao.insertLedgerEntries(
                listOf(
                    LedgerEntryEntity(
                        id = "ldg_spanish",
                        debitWalletId = "wallet_$DEMO_USER_ID",
                        creditWalletId = "wallet_user_chloe",
                        bookingId = "bkg_completed_spanish",
                        amount = 30,
                        description = "Conversational Spanish (30 min)",
                        createdAt = now - 5 * day
                    )
                )
            )

            // Conversations & Messages
            dao.insertConversations(
                listOf(
                    ConversationEntity(
                        id = "conv_maya_omar",
                        listingId = "lst_bike",
                        bookingId = "bkg_active_bike",
                        participantAId = DEMO_USER_ID,
                        participantBId = "user_omar",
                        lastMessagePreview = "Awesome, see you Saturday at 11 near Laurelhurst!",
                        lastMessageAt = now - 3 * hour
                    ),
                    ConversationEntity(
                        id = "conv_maya_elena",
                        listingId = "lst_sourdough",
                        bookingId = "bkg_pending_sourdough",
                        participantAId = DEMO_USER_ID,
                        participantBId = "user_elena",
                        lastMessagePreview = "Does Sunday 10 AM work for the sourdough session?",
                        lastMessageAt = now - 4 * hour
                    )
                )
            )

            dao.insertMessages(
                listOf(
                    MessageEntity("msg_1", "conv_maya_omar", DEMO_USER_ID, "Hi Omar! My front brake has been rubbing slightly.", now - 8 * hour),
                    MessageEntity("msg_2", "conv_maya_omar", "user_omar", "No problem at all — easy 30–45 min fix. Saturday 11 AM?", now - 5 * hour),
                    MessageEntity("msg_3", "conv_maya_omar", DEMO_USER_ID, "Confirmed! Looking forward to it.", now - 4 * hour),
                    MessageEntity("msg_4", "conv_maya_omar", "user_omar", "Awesome, see you Saturday at 11 near Laurelhurst!", now - 3 * hour),
                    MessageEntity("msg_5", "conv_maya_elena", "user_elena", "Hey Maya! Does Sunday 10 AM work for the sourdough session?", now - 4 * hour)
                )
            )

            // Notifications
            dao.insertNotifications(
                listOf(
                    NotificationEntity(
                        id = "notif_1",
                        userId = DEMO_USER_ID,
                        title = "New Exchange Request",
                        body = "Elena Vance requested your Sourdough Workshop (60 cr).",
                        type = "BOOKING",
                        referenceId = "bkg_pending_sourdough",
                        isRead = false,
                        createdAt = now - 4 * hour
                    ),
                    NotificationEntity(
                        id = "notif_2",
                        userId = DEMO_USER_ID,
                        title = "Exchange Confirmed",
                        body = "Bike Tune-Up with Omar Haddad is confirmed.",
                        type = "BOOKING",
                        referenceId = "bkg_active_bike",
                        isRead = false,
                        createdAt = now - 6 * hour
                    )
                )
            )

            // Sample Review
            dao.insertReviews(
                listOf(
                    ReviewEntity(
                        id = "rev_1",
                        bookingId = "bkg_seed_prev",
                        reviewerId = "user_lucas",
                        revieweeId = DEMO_USER_ID,
                        rating = 5,
                        punctuality = 5,
                        quality = 5,
                        comment = "Maya gave super actionable Figma feedback and shared a great component checklist!",
                        createdAt = now - 9 * day
                    )
                )
            )
        }
    }
}
