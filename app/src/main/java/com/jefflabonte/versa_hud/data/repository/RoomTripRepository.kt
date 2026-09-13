package com.jefflabonte.versa_hud.data.repository

import com.jefflabonte.versa_hud.data.local.TripDao
import com.jefflabonte.versa_hud.data.local.toDomain
import com.jefflabonte.versa_hud.data.local.toEntity
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomTripRepository @Inject constructor(
    private val tripDao: TripDao
) : TripRepository {

    override fun getAllTrips(): Flow<List<TripData>> {
        return tripDao.getAllTrips().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getTripById(id: Int): TripData? {
        return tripDao.getTripById(id)?.toDomain()
    }

    override suspend fun insertTrip(trip: TripData) {
        tripDao.insertTrip(trip.toEntity())
    }

    override suspend fun updateTrip(trip: TripData) {
        tripDao.updateTrip(trip.toEntity())
    }

    override suspend fun deleteTrip(trip: TripData) {
        tripDao.deleteTrip(trip.toEntity())
    }
}
