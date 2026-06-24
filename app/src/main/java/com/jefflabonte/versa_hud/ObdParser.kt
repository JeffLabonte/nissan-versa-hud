package com.jefflabonte.versa_hud

import android.util.Log
import java.util.Locale

/**
 * Utility class for parsing OBD-II responses.
 */
object ObdParser {

    private fun cleanResponse(response: String): String {
        return response.replace(" ", "").replace("\r", "").replace("\n", "").replace(">", "")
    }

    fun parseSpeedFromResponse(response: String): Int? {
        val clean = cleanResponse(response)
        return if (clean.contains("410D")) {
            try {
                val index = clean.indexOf("410D")
                val hexValue = clean.substring(index + 4, index + 6)
                hexValue.toInt(16)
            } catch (e: Exception) {
                Log.e("ObdParser", "Failed to parse speed: $response", e)
                null
            }
        } else null
    }

    fun parseRpmFromResponse(response: String): Int? {
        val clean = cleanResponse(response)
        return if (clean.contains("410C")) {
            try {
                val index = clean.indexOf("410C")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                val b = clean.substring(index + 6, index + 8).toInt(16)
                (a * 256 + b) / 4
            } catch (e: Exception) {
                Log.e("ObdParser", "Failed to parse rpm: $response", e)
                null
            }
        } else null
    }

    fun parseFuelLevelFromResponse(response: String): Float? {
        val clean = cleanResponse(response)
        return if (clean.contains("412F")) {
            try {
                val index = clean.indexOf("412F")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                a * 100f / 255f
            } catch (e: Exception) {
                Log.e("ObdParser", "Failed to parse fuel level: $response", e)
                null
            }
        } else null
    }

    /**
     * Parses standard Engine Coolant Temperature (PID 0105).
     * Formula: A - 40
     */
    fun parseCoolantTemperatureFromResponse(response: String): String? {
        val clean = cleanResponse(response)
        return if (clean.contains("4105")) {
            try {
                val index = clean.indexOf("4105")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                val temp = a - 40
                "$temp °C"
            } catch (e: Exception) {
                null
            }
        } else null
    }

    /**
     * Parses Engine Fuel Rate (PID 015E).
     * Formula: ((A*256)+B) / 20
     */
    fun parseFuelRateFromResponse(response: String): String {
        val clean = cleanResponse(response)
        return if (clean.contains("415E")) {
            try {
                val index = clean.indexOf("415E")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                val b = clean.substring(index + 6, index + 8).toInt(16)
                val rate = (256.0 * a + b) / 20.0
                String.format(Locale.US, "%.1f L/h", rate)
            } catch (e: Exception) {
                "Parse Error"
            }
        } else {
            "Not Supported"
        }
    }
}
