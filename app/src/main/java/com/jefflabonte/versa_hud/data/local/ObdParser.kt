package com.jefflabonte.versa_hud.data.local

import android.util.Log
import java.util.Locale

/**
 * Utility class for parsing OBD-II responses and formatting them for UI display.
 */
object ObdParser {

    private const val TAG = "ObdParser"

    private fun cleanResponse(response: String): String {
        return response.replace(" ", "").replace("\r", "").replace("\n", "").replace(">", "")
    }

    fun parseSpeedValue(response: String): Int? {
        val clean = cleanResponse(response)
        return if (clean.contains("410D")) {
            try {
                val index = clean.indexOf("410D")
                val value = clean.substring(index + 4, index + 6).toInt(16)
                value
            } catch (e: Exception) {
                null
            }
        } else null
    }

    fun parseRpmValue(response: String): Int? {
        val clean = cleanResponse(response)
        return if (clean.contains("410C")) {
            try {
                val index = clean.indexOf("410C")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                val b = clean.substring(index + 6, index + 8).toInt(16)
                (a * 256 + b) / 4
            } catch (e: Exception) {
                null
            }
        } else null
    }

    fun parseFuelLevelValue(response: String): Float? {
        val clean = cleanResponse(response)
        return if (clean.contains("412F")) {
            try {
                val index = clean.indexOf("412F")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                a * 100f / 255f
            } catch (e: Exception) {
                null
            }
        } else null
    }

    fun parseCoolantTemperatureValue(response: String): Int? {
        val clean = cleanResponse(response)
        return if (clean.contains("4105")) {
            try {
                val index = clean.indexOf("4105")
                clean.substring(index + 4, index + 6).toInt(16) - 40
            } catch (e: Exception) {
                null
            }
        } else null
    }

    fun parseFuelRateValue(response: String): Double? {
        val clean = cleanResponse(response)
        return if (clean.contains("415E")) {
            try {
                val index = clean.indexOf("415E")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                val b = clean.substring(index + 6, index + 8).toInt(16)
                (256.0 * a + b) / 20.0
            } catch (e: Exception) {
                null
            }
        } else null
    }

    fun formatFuelConsumed(liters: Double): String = String.format(Locale.US, "%.3f L", liters)
}
