package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.repository.ObdRepository
import io.mockk.verify
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class GetObdMetricsUseCaseTest {

    private val obdRepository: ObdRepository = mockk(relaxed = true)
    private val useCase = GetObdMetricsUseCase(obdRepository)

    @Test
    fun `invoke exposes the repository metrics flow`() = runTest {
        val flow = MutableStateFlow<ObdMetrics?>(null)
        org.junit.jupiter.api.Assertions.assertNotNull(obdRepository.metricsFlow)
        // repository's metricsFlow is read directly by the use case.
        val exposed = useCase()
        assertSame(obdRepository.metricsFlow, exposed)
        flow.value = null // no-op to keep flow referenced
    }

    @Test
    fun `startMonitoring delegates with interval`() {
        useCase.startMonitoring(intervalMs = 1234L)
        verify(exactly = 1) { obdRepository.startMonitoring(1234L) }
    }

    @Test
    fun `stopMonitoring delegates`() {
        useCase.stopMonitoring()
        verify(exactly = 1) { obdRepository.stopMonitoring() }
    }
}
