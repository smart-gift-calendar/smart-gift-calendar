package com.smartgiftcalendar.app.di

import com.smartgiftcalendar.app.data.repository.AuthApiRepositoryImpl
import com.smartgiftcalendar.app.data.repository.AuthRepositoryImpl
import com.smartgiftcalendar.app.data.repository.BirthdayRepositoryImpl
import com.smartgiftcalendar.app.data.repository.StoreRepositoryImpl
import com.smartgiftcalendar.app.domain.repository_interfaces.AuthApiRepository
import com.smartgiftcalendar.app.domain.repository_interfaces.AuthRepository
import com.smartgiftcalendar.app.domain.repository_interfaces.BirthdayRepository
import com.smartgiftcalendar.app.domain.repository_interfaces.StoreRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Wires repository interfaces to their data-layer implementations. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindAuthApiRepository(impl: AuthApiRepositoryImpl): AuthApiRepository

    @Binds
    @Singleton
    abstract fun bindBirthdayRepository(impl: BirthdayRepositoryImpl): BirthdayRepository

    @Binds
    @Singleton
    abstract fun bindStoreRepository(impl: StoreRepositoryImpl): StoreRepository
}
