package com.jefflabonte.versa_hud.data.local

/**
 * Utility object for parsing raw ELM327/OBD-II PID responses into typed values.
 */
object ObdParser {

    private fun cleanResponse(response: String): String {
        return response
            .replace(Regex("[\\s>]"), "")
            .uppercase()
    }

    fun parseSpeedValue(response: String): Int? {
        return parsePayload(response, "410D", 1)?.first()?.toInt()
    }

    fun parseRpmValue(response: String): Int? {
        val payload = parsePayload(response, "410C", 2) ?: return null
        return (payload[0] * 256 + payload[1]) / 4
    }

    fun parseFuelLevelValue(response: String): Float? {
        val payload = parsePayload(response, "412F", 1) ?: return null
        return payload.first() * 100f / 255f
    }

    fun parseCoolantTemperatureValue(response: String): Int? {
        val payload = parsePayload(response, "4105", 1) ?: return null
        return payload.first() - 40
    }

    fun parseFuelRateValue(response: String): Double? {
        val payload = parsePayload(response, "415E", 2) ?: return null
        return (256.0 * payload[0] + payload[1]) / 20.0
    }

    private fun parsePayload(response: String, marker: String, byteCount: Int): List<Int>? {
        val clean = cleanResponse(response)
        val markerIndex = clean.indexOf(marker)
        if (markerIndex < 0) return null

        val payloadStart = markerIndex + marker.length
        val payloadEnd = payloadStart + byteCount * 2
        if (payloadEnd > clean.length) return null

        val payload = clean.substring(payloadStart, payloadEnd)
        if (payload.any { it !in HEX_DIGITS }) return null

        return payload.chunked(2).map { it.toInt(16) }
    }

    private const val HEX_DIGITS = "0123456789ABCDEF"
}
