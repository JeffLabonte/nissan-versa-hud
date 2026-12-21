package com.jefflabonte.versa_hud.domain.model

/**
 * Data structure holding all periodically polled OBD-II metrics.
 */
data class ObdMetrics(
    val speed: Int? = null,
    val rpm: Int? = null,
    val fuelLevel: Float? = null,
    val coolantTemperature: Int? = null,
    val fuelRate: Double? = null,
    val communicationDelayMs: Long? = null,
    /**
     * Identifies each polling sample so equal-valued readings are still
     * delivered through the repository StateFlow.
     */
    val sampleSequence: Long = 0L
)
