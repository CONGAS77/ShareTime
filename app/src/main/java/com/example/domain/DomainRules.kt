package com.example.domain

import java.time.LocalDate
import java.time.Period
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

enum class ListingType(val label: String) {
    OFFER("Offer"),
    REQUEST("Request")
}

enum class Modality(val label: String) {
    IN_PERSON("In Person"),
    REMOTE("Remote"),
    HYBRID("Hybrid")
}

enum class ListingStatus {
    PUBLISHED,
    PAUSED,
    ARCHIVED
}

enum class BookingStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    COUNTER_PROPOSED("Counter-Proposed"),
    CONFIRMED("Confirmed"),
    IN_PROGRESS("In Progress"),
    AWAITING_CONFIRMATION("Awaiting Confirmation"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    DISPUTED("Disputed"),
    EXPIRED("Expired");

    val isTerminal: Boolean
        get() = this == COMPLETED || this == CANCELLED || this == EXPIRED
}

enum class BookingActor {
    PROVIDER,
    REQUESTER
}

enum class BookingAction(val label: String) {
    ACCEPT("Accept"),
    REFUSE("Refuse"),
    COUNTER("Counter-Propose"),
    CONFIRM("Confirm"),
    START("Start Exchange"),
    COMPLETE_PROVIDER("Mark Done"),
    COMPLETE_REQUESTER("Confirm Completion"),
    CANCEL("Cancel"),
    DISPUTE("Dispute")
}

data class TransitionValidation(
    val allowed: Boolean,
    val nextStatus: BookingStatus? = null,
    val errorMessage: String? = null
)

object BookingStateMachine {

    fun validateTransition(
        currentStatus: BookingStatus,
        action: BookingAction,
        actor: BookingActor
    ): TransitionValidation {
        if (currentStatus == BookingStatus.COMPLETED) {
            return TransitionValidation(false, errorMessage = "Completed exchanges cannot be modified.")
        }
        if (currentStatus == BookingStatus.CANCELLED || currentStatus == BookingStatus.EXPIRED) {
            return TransitionValidation(false, errorMessage = "This exchange is already closed.")
        }

        return when (currentStatus) {
            BookingStatus.PENDING -> when (action) {
                BookingAction.ACCEPT -> if (actor == BookingActor.PROVIDER) {
                    TransitionValidation(true, BookingStatus.ACCEPTED)
                } else {
                    TransitionValidation(false, errorMessage = "Only the provider can accept a pending request.")
                }
                BookingAction.REFUSE -> if (actor == BookingActor.PROVIDER) {
                    TransitionValidation(true, BookingStatus.CANCELLED)
                } else {
                    TransitionValidation(false, errorMessage = "Only the provider can refuse; requester may cancel.")
                }
                BookingAction.COUNTER -> if (actor == BookingActor.PROVIDER) {
                    TransitionValidation(true, BookingStatus.COUNTER_PROPOSED)
                } else {
                    TransitionValidation(false, errorMessage = "Only the provider can send a counter-proposal.")
                }
                BookingAction.CANCEL -> if (actor == BookingActor.REQUESTER) {
                    TransitionValidation(true, BookingStatus.CANCELLED)
                } else {
                    TransitionValidation(false, errorMessage = "Providers should refuse instead of cancelling pending requests.")
                }
                BookingAction.DISPUTE -> TransitionValidation(true, BookingStatus.DISPUTED)
                else -> TransitionValidation(false, errorMessage = "Action ${action.label} is not valid for pending exchanges.")
            }

            BookingStatus.COUNTER_PROPOSED -> when (action) {
                BookingAction.ACCEPT -> if (actor == BookingActor.REQUESTER) {
                    TransitionValidation(true, BookingStatus.ACCEPTED)
                } else {
                    TransitionValidation(false, errorMessage = "Waiting for the requester to accept the counter-proposal.")
                }
                BookingAction.REFUSE, BookingAction.CANCEL -> TransitionValidation(true, BookingStatus.CANCELLED)
                BookingAction.DISPUTE -> TransitionValidation(true, BookingStatus.DISPUTED)
                else -> TransitionValidation(false, errorMessage = "Action ${action.label} is not valid on a counter-proposal.")
            }

            BookingStatus.ACCEPTED -> when (action) {
                BookingAction.CONFIRM -> if (actor == BookingActor.REQUESTER) {
                    TransitionValidation(true, BookingStatus.CONFIRMED)
                } else {
                    TransitionValidation(false, errorMessage = "Only the requester confirms the accepted slot.")
                }
                BookingAction.CANCEL -> TransitionValidation(true, BookingStatus.CANCELLED)
                BookingAction.DISPUTE -> TransitionValidation(true, BookingStatus.DISPUTED)
                else -> TransitionValidation(false, errorMessage = "Action ${action.label} is not valid in Accepted state.")
            }

            BookingStatus.CONFIRMED -> when (action) {
                BookingAction.START -> TransitionValidation(true, BookingStatus.IN_PROGRESS)
                BookingAction.CANCEL -> TransitionValidation(true, BookingStatus.CANCELLED)
                BookingAction.DISPUTE -> TransitionValidation(true, BookingStatus.DISPUTED)
                else -> TransitionValidation(false, errorMessage = "Action ${action.label} is not valid in Confirmed state.")
            }

            BookingStatus.IN_PROGRESS -> when (action) {
                BookingAction.COMPLETE_PROVIDER -> if (actor == BookingActor.PROVIDER) {
                    TransitionValidation(true, BookingStatus.AWAITING_CONFIRMATION)
                } else {
                    TransitionValidation(false, errorMessage = "The provider marks the session done first.")
                }
                BookingAction.CANCEL -> TransitionValidation(true, BookingStatus.CANCELLED)
                BookingAction.DISPUTE -> TransitionValidation(true, BookingStatus.DISPUTED)
                else -> TransitionValidation(false, errorMessage = "Action ${action.label} is not valid while In Progress.")
            }

            BookingStatus.AWAITING_CONFIRMATION -> when (action) {
                BookingAction.COMPLETE_REQUESTER -> if (actor == BookingActor.REQUESTER) {
                    TransitionValidation(true, BookingStatus.COMPLETED)
                } else {
                    TransitionValidation(false, errorMessage = "Waiting for requester to confirm completion and release credits.")
                }
                BookingAction.CANCEL -> TransitionValidation(true, BookingStatus.CANCELLED)
                BookingAction.DISPUTE -> TransitionValidation(true, BookingStatus.DISPUTED)
                else -> TransitionValidation(false, errorMessage = "Action ${action.label} is not valid while Awaiting Confirmation.")
            }

            BookingStatus.DISPUTED -> when (action) {
                BookingAction.CANCEL -> TransitionValidation(true, BookingStatus.CANCELLED)
                else -> TransitionValidation(false, errorMessage = "Disputed exchanges can only be resolved via cancellation.")
            }

            BookingStatus.COMPLETED, BookingStatus.CANCELLED, BookingStatus.EXPIRED ->
                TransitionValidation(false, errorMessage = "Exchange is already finished.")
        }
    }

    fun availableActions(status: BookingStatus, actor: BookingActor): List<BookingAction> {
        return BookingAction.entries.filter { action ->
            validateTransition(status, action, actor).allowed
        }
    }
}

object DomainValidators {
    fun isAdult(
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        return try {
            val dob = LocalDate.of(birthYear, birthMonth, birthDay)
            if (dob.isAfter(today)) return false
            Period.between(dob, today).years >= 18
        } catch (_: Exception) {
            false
        }
    }

    fun isValidCreditAmount(credits: Int): Boolean = credits > 0

    fun formatCredits(credits: Int): String {
        val absCredits = kotlin.math.abs(credits)
        val sign = if (credits < 0) "-" else ""
        val hours = absCredits / 60
        val mins = absCredits % 60
        return when {
            hours == 0 -> "$sign$mins min ($sign$absCredits cr)"
            mins == 0 -> "$sign${hours}h ($sign$absCredits cr)"
            else -> "$sign${hours}h ${mins}m ($sign$absCredits cr)"
        }
    }

    fun formatCreditsCompact(credits: Int): String {
        val hours = credits / 60
        val mins = credits % 60
        return when {
            hours == 0 -> "${mins}m"
            mins == 0 -> "${hours}h"
            else -> "${hours}h ${mins}m"
        }
    }

    /**
     * Rounds geographic coordinates to ~1.1 km precision (2 decimal places)
     * so exact user addresses are never stored or exposed.
     */
    fun sanitizeLocationForDisplay(lat: Double, lng: Double): Pair<Double, Double> {
        val roundedLat = round(lat * 100.0) / 100.0
        val roundedLng = round(lng * 100.0) / 100.0
        return roundedLat to roundedLng
    }

    fun approximateDistanceKm(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return round(earthRadiusKm * c * 10.0) / 10.0
    }
}

data class MatchResult(
    val score: Int,
    val reasons: List<String>
)

object SmartMatchingEngine {
    fun scoreListing(
        listingTitle: String,
        listingDescription: String,
        listingCategoryName: String,
        listingType: ListingType,
        listingModality: Modality,
        listingCity: String,
        listingLat: Double?,
        listingLng: Double?,
        providerRating: Double,
        providerExchangesGiven: Int,
        userWantedSkills: List<String>,
        userOfferedSkills: List<String>,
        userCity: String,
        userLat: Double?,
        userLng: Double?
    ): MatchResult {
        var score = 25 // Base community baseline
        val reasons = mutableListOf<String>()

        val haystack = "$listingTitle $listingDescription $listingCategoryName".lowercase()
        val relevantUserSkills = if (listingType == ListingType.OFFER) userWantedSkills else userOfferedSkills

        val skillMatches = relevantUserSkills.filter { skill ->
            val trimmed = skill.trim().lowercase()
            trimmed.isNotEmpty() && haystack.contains(trimmed)
        }

        if (skillMatches.isNotEmpty()) {
            score += (skillMatches.size * 22).coerceAtMost(35)
            val label = if (listingType == ListingType.OFFER) "Matches wanted skill" else "Matches your skill"
            reasons.add("$label: ${skillMatches.first()}")
        }

        if (userCity.isNotBlank() && listingCity.equals(userCity, ignoreCase = true)) {
            score += 20
            reasons.add("Same city ($listingCity)")
        } else if (listingModality == Modality.REMOTE || listingModality == Modality.HYBRID) {
            score += 14
            reasons.add("${listingModality.label} friendly")
        }

        if (userLat != null && userLng != null && listingLat != null && listingLng != null) {
            val dist = DomainValidators.approximateDistanceKm(userLat, userLng, listingLat, listingLng)
            if (dist <= 5.0 && reasons.none { it.startsWith("Same city") }) {
                score += 10
                reasons.add("~${dist.toInt().coerceAtLeast(1)} km away")
            }
        }

        if (providerRating >= 4.7 && providerExchangesGiven >= 2) {
            score += 15
            reasons.add("Top rated (${String.format("%.1f", providerRating)}★)")
        } else if (providerRating >= 4.0) {
            score += 8
        }

        if (reasons.isEmpty()) {
            reasons.add("Active community ${listingType.label.lowercase()}")
        }

        return MatchResult(
            score = score.coerceIn(10, 99),
            reasons = reasons.take(3)
        )
    }
}
