# SHARETIME (Android)

> *Your Time. Your Value.*

Native Android application (Kotlin + Jetpack Compose + Material 3 + Room) for community skill-sharing and time-banking where **1 credit = 1 minute**.

## Features Implemented

- **Authentication & 18+ Verification**: Email sign-in, 18+ age-verified registration with 60 welcome credits, and instant Demo Member access (`Maya Lin`).
- **Profile Onboarding & Skills**: Set up display name, city, bio, offered skills, and wanted skills.
- **Home & Smart Matching**: Time wallet summary card, quick category browsing across 11 categories, explainable Smart Matching scores, and community listings feed.
- **Explore & Filters**: Full-text search, Offer/Request toggle, category and modality (`In Person`, `Remote`, `Hybrid`) filters, and saved favorites.
- **Publish Exchanges**: Create offers or requests with duration (`15m–120m` = credits), optional Photo Picker image, and privacy-rounded (~1 km) approximate location.
- **Booking State Machine & Atomic Ledger**: Full exchange lifecycle (`Pending` -> `Accepted` -> `Confirmed` -> `In Progress` -> `Awaiting Confirmation` -> `Completed`, plus `Counter-Proposed`, `Cancelled`, `Disputed`) backed by atomic Room transactions, idempotency keys, credit reservations, double-entry `LedgerEntry` records, and refunds.
- **Messaging & Reviews**: In-app conversations between participants, post-exchange multi-criteria reviews (`rating`, `punctuality`, `quality`), notifications, reporting, blocking, and GDPR soft-delete.

## Architecture

- **UI**: Jetpack Compose, Material Design 3, Navigation Compose (`@Serializable` routes), adaptive `NavigationBar` / `NavigationRail`.
- **State**: `ShareTimeViewModel` + `StateFlow` + `collectAsStateWithLifecycle`.
- **Persistence**: Room Database (`ShareTimeDatabase`, `ShareTimeDao`) + DataStore Preferences (`SessionPreferences`).
- **Domain**: `DomainRules.kt` (`BookingStateMachine`, `DomainValidators`, `SmartMatchingEngine`).

## Build & Test

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```
