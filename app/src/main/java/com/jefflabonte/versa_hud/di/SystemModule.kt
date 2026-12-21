package com.jefflabonte.versa_hud.di

import com.jefflabonte.versa_hud.data.system.SystemTimeProvider
import com.jefflabonte.versa_hud.domain.system.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SystemModule {

    @Binds
    @Singleton
    abstract fun bindTimeProvider(systemTimeProvider: SystemTimeProvider): TimeProvider
}
