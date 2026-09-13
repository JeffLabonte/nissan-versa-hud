package com.jefflabonte.versa_hud.domain.model

/**
 * Explicit lifecycle transitions detected for the current trip.
 */
enum class TripTransition {
    /** Engine just turned on: a brand-new trip has started. */
    STARTED,

    /** Engine just turned off: the current trip has ended and totals are final. */
    ENDED
}

/**
 * Result of applying one OBD metrics cycle to the trip state machine.
 *
 * @param tripData The next trip state to publish.
 * @param transition The lifecycle transition detected during this cycle, if any.
 */
data class TripStateResult(
    val tripData: TripData,
    val transition: TripTransition? = null
)
