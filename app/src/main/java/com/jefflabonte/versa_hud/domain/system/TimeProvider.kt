package com.jefflabonte.versa_hud.domain.system

fun interface TimeProvider {
    fun nowMillis(): Long
}
