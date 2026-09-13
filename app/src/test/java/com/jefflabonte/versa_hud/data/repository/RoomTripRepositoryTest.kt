package com.jefflabonte.versa_hud.data.repository

import app.cash.turbine.test
import com.jefflabonte.versa_hud.data.local.TripDao
import com.jefflabonte.versa_hud.data.local.TripEntity
import com.jefflabonte.versa_hud.data.local.toDomain
import com.jefflabonte.versa_hud.data.local.toEntity
import com.jefflabonte.versa_hud.domain.model.TripData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RoomTripRepositoryTest {

    private val tripDao: TripDao = mockk(relaxed = true)
    private val repository = RoomTripRepository(tripDao)

    @Test
    fun `getAllTrips maps entities to domain`() = runTest {
        val entity = TripData(id = 1, distanceKm = 12.5).toEntity()
        every { tripDao.getAllTrips() } returns flowOf(listOf(entity))

        repository.getAllTrips().test {
            val trips = awaitItem()
            assertEquals(1, trips.size)
            assertEquals(12.5, trips.first().distanceKm, 0.001)
            assertTrue(trips.first().isInitialized)
            awaitComplete()
        }
    }

    @Test
    fun `getTripById maps single entity`() = runTest {
        val entity = TripData(id = 2, distanceKm = 3.0).toEntity()
        coEvery { tripDao.getTripById(2) } returns entity
        coEvery { tripDao.getTripById(99) } returns null

        assertEquals(3.0, repository.getTripById(2)!!.distanceKm, 0.001)
        assertNull(repository.getTripById(99))
    }

    @Test
    fun `insertTrip delegates with mapped entity`() = runTest {
        val trip = TripData(id = 0, distanceKm = 5.0, fuelConsumedLiters = 0.4)
        repository.insertTrip(trip)
        coVerify(exactly = 1) { tripDao.insertTrip(trip.toEntity()) }
    }

    @Test
    fun `updateTrip delegates with mapped entity`() = runTest {
        val trip = TripData(id = 1, distanceKm = 7.0)
        repository.updateTrip(trip)
        coVerify(exactly = 1) { tripDao.updateTrip(trip.toEntity()) }
    }

    @Test
    fun `deleteTrip delegates with mapped entity`() = runTest {
        val trip = TripData(id = 1, distanceKm = 7.0)
        repository.deleteTrip(trip)
        coVerify(exactly = 1) { tripDao.deleteTrip(trip.toEntity()) }
    }
}
