package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.repository.ObdRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class GetObdMetricsUseCase @Inject constructor(
    private val obdRepository: ObdRepository
) {
    operator fun invoke(): StateFlow<ObdMetrics?> = obdRepository.metricsFlow

    fun startMonitoring(intervalMs: Long = 2000) {
        obdRepository.startMonitoring(intervalMs)
    }

    fun stopMonitoring() {
        obdRepository.stopMonitoring()
    }
}
