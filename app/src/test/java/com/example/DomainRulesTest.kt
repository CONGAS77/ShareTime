package com.example

import com.example.domain.BookingAction
import com.example.domain.BookingActor
import com.example.domain.BookingStateMachine
import com.example.domain.BookingStatus
import com.example.domain.DomainValidators
import com.example.domain.ListingType
import com.example.domain.Modality
import com.example.domain.SmartMatchingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DomainRulesTest {

    @Test
    fun ageVerification_accepts18PlusAndRejectsMinors() {
        val today = LocalDate.of(2026, 11, 28)
        assertTrue(DomainValidators.isAdult(2008, 11, 28, today))
        assertTrue(DomainValidators.isAdult(1995, 6, 15, today))
        assertFalse(DomainValidators.isAdult(2009, 11, 28, today))
        assertFalse(DomainValidators.isAdult(2026, 1, 1, today))
    }

    @Test
    fun bookingStateMachine_enforcesActorAndTerminalRules() {
        val acceptByProvider = BookingStateMachine.validateTransition(
            BookingStatus.PENDING,
            BookingAction.ACCEPT,
            BookingActor.PROVIDER
        )
        assertTrue(acceptByProvider.allowed)
        assertEquals(BookingStatus.ACCEPTED, acceptByProvider.nextStatus)

        val acceptByRequester = BookingStateMachine.validateTransition(
            BookingStatus.PENDING,
            BookingAction.ACCEPT,
            BookingActor.REQUESTER
        )
        assertFalse(acceptByRequester.allowed)

        val modifyCompleted = BookingStateMachine.validateTransition(
            BookingStatus.COMPLETED,
            BookingAction.CANCEL,
            BookingActor.REQUESTER
        )
        assertFalse(modifyCompleted.allowed)
    }

    @Test
    fun wallet_validatesPositiveCreditsAndFormatsMinutes() {
        assertTrue(DomainValidators.isValidCreditAmount(45))
        assertFalse(DomainValidators.isValidCreditAmount(0))
        assertFalse(DomainValidators.isValidCreditAmount(-10))
        assertEquals("45 min (45 cr)", DomainValidators.formatCredits(45))
        assertEquals("1h 30m (90 cr)", DomainValidators.formatCredits(90))
    }

    @Test
    fun privacyLocation_roundsToApproxOneKilometerAndSmartMatchScoresHigher() {
        val (lat, lng) = DomainValidators.sanitizeLocationForDisplay(45.523489, -122.676482)
        assertEquals(45.52, lat, 0.0001)
        assertEquals(-122.68, lng, 0.0001)

        val highMatch = SmartMatchingEngine.scoreListing(
            listingTitle = "Beginner Guitar Lesson",
            listingDescription = "Acoustic fingerpicking session",
            listingCategoryName = "Music & Arts",
            listingType = ListingType.OFFER,
            listingModality = Modality.IN_PERSON,
            listingCity = "Portland",
            listingLat = 45.52,
            listingLng = -122.68,
            providerRating = 4.9,
            providerExchangesGiven = 8,
            userWantedSkills = listOf("Guitar"),
            userOfferedSkills = listOf("Figma"),
            userCity = "Portland",
            userLat = 45.52,
            userLng = -122.68
        )
        val lowMatch = SmartMatchingEngine.scoreListing(
            listingTitle = "Tax Prep",
            listingDescription = "Accounting review",
            listingCategoryName = "Career & Finance",
            listingType = ListingType.OFFER,
            listingModality = Modality.IN_PERSON,
            listingCity = "Miami",
            listingLat = 25.76,
            listingLng = -80.19,
            providerRating = 3.8,
            providerExchangesGiven = 1,
            userWantedSkills = listOf("Guitar"),
            userOfferedSkills = listOf("Figma"),
            userCity = "Portland",
            userLat = 45.52,
            userLng = -122.68
        )
        assertTrue(highMatch.score > lowMatch.score)
    }
}
