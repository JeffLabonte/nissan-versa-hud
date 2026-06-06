package com.jefflabonte.versa_hud

import android.util.Log
import java.util.Locale

fun parseSpeedFromResponse(response: String): Int? {
  val clean = response.replace(" ", "").replace("\r", "").replace("\n", "")
  return if (clean.contains("410D")) {
    try {
      val index = clean.indexOf("410D")
      val hexValue = clean.substring(index + 4, index + 6)
      hexValue.toInt(16)
    } catch (e: Exception) {
      Log.e("ObdParser", "Failed to parse speed: $response", e)
      null
    }
  } else {
    null
  }
}

fun parseRpmFromResponse(response: String): Int? {
  val clean = response.replace(" ", "").replace("\r", "").replace("\n", "")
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
  val clean = response.replace(" ", "").replace("\r", "").replace("\n", "")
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

fun parseCoolantTemperatureFromResponse(response: String): String? {
  val clean = response.replace(" ", "").replace("\r", "").replace("\n", "")
  return if (clean.contains("4114")) {
    try {
      val index = clean.indexOf("4114")
      // Formula extraction: bytes A and B starting after "4114"
      val a = clean.substring(index + 4, index + 6).toInt(16)
      val b = clean.substring(index + 6, index + 8).toInt(16)
      // The calculation (A * 256 + B) / 40.0 was used in ObdManager to get C
      String.format(Locale.US, "%.1f °C", ((a * 256 + b) / 40.0))
    } catch (e: Exception) {
      null
    }
  } else null
}
