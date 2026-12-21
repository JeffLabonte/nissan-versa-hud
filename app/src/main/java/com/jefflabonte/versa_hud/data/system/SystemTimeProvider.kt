package com.jefflabonte.versa_hud.data.system

import com.jefflabonte.versa_hud.domain.system.TimeProvider
import javax.inject.Inject

class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
