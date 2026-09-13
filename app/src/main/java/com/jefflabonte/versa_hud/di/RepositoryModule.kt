package com.jefflabonte.versa_hud.di

import com.jefflabonte.versa_hud.data.bluetooth.BluetoothObdSocketFactory
import com.jefflabonte.versa_hud.data.bluetooth.ObdSocketFactory
import com.jefflabonte.versa_hud.data.repository.BluetoothObdRepository
import com.jefflabonte.versa_hud.data.repository.DataStoreSettingsRepository
import com.jefflabonte.versa_hud.data.repository.RoomTripRepository
import com.jefflabonte.versa_hud.data.system.AndroidBluetoothDeviceSource
import com.jefflabonte.versa_hud.domain.repository.ObdRepository
import com.jefflabonte.versa_hud.domain.repository.SettingsRepository
import com.jefflabonte.versa_hud.domain.repository.TripRepository
import com.jefflabonte.versa_hud.domain.system.BluetoothDeviceSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTripRepository(
        roomTripRepository: RoomTripRepository
    ): TripRepository

    @Binds
    @Singleton
    abstract fun bindObdRepository(
        bluetoothObdRepository: BluetoothObdRepository
    ): ObdRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        dataStoreSettingsRepository: DataStoreSettingsRepository
    ): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindObdSocketFactory(
        bluetoothObdSocketFactory: BluetoothObdSocketFactory
    ): ObdSocketFactory

    @Binds
    @Singleton
    abstract fun bindBluetoothDeviceSource(
        androidBluetoothDeviceSource: AndroidBluetoothDeviceSource
    ): BluetoothDeviceSource
}
