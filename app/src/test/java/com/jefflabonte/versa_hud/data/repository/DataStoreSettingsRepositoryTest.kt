package com.jefflabonte.versa_hud.data.repository

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.function.Executable
import org.junit.jupiter.api.Test

class DataStoreSettingsRepositoryTest {

    @Test
    fun `rejects zero capacity at persistence boundary`() {
        assertThrows(
            IllegalArgumentException::class.java,
            Executable {
                validateFuelTankCapacityLiters(0.0)
            }
        )
    }

    @Test
    fun `rejects negative capacity at persistence boundary`() {
        assertThrows(
            IllegalArgumentException::class.java,
            Executable {
                validateFuelTankCapacityLiters(-1.0)
            }
        )
    }

    @Test
    fun `rejects non-finite capacity at persistence boundary`() {
        assertThrows(
            IllegalArgumentException::class.java,
            Executable {
                validateFuelTankCapacityLiters(Double.NaN)
            }
        )

        assertThrows(
            IllegalArgumentException::class.java,
            Executable {
                validateFuelTankCapacityLiters(Double.POSITIVE_INFINITY)
            }
        )
    }

    @Test
    fun `allows null removal and finite positive capacities`() {
        assertDoesNotThrow { validateFuelTankCapacityLiters(null) }
        assertDoesNotThrow { validateFuelTankCapacityLiters(Double.MIN_VALUE) }
        assertDoesNotThrow { validateFuelTankCapacityLiters(42.0) }
    }
}
