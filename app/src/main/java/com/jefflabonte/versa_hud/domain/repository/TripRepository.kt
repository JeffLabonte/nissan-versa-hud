package com.jefflabonte.versa_hud.domain.repository

import com.jefflabonte.versa_hud.domain.model.TripData
import kotlinx.coroutines.flow.Flow

interface TripRepository {
    fun getAllTrips(): Flow<List<TripData>>
    suspend fun getTripById(id: Int): TripData?
    suspend fun insertTrip(trip: TripData)
    suspend fun deleteTrip(trip: TripData)
    suspend fun updateTrip(trip: TripData)
}
