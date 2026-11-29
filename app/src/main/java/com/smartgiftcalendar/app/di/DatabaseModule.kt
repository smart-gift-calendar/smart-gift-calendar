package com.smartgiftcalendar.app.di

import android.content.Context
import com.smartgiftcalendar.app.data.local.AppDatabase
import com.smartgiftcalendar.app.data.local.SessionStore
import com.smartgiftcalendar.app.data.local.dao.BirthdayEventDao
import com.smartgiftcalendar.app.data.local.dao.GiftEntityDao
import com.smartgiftcalendar.app.data.local.dao.OrderDao
import com.smartgiftcalendar.app.data.local.dao.UserDao
import com.smartgiftcalendar.app.data.local.dao.UserProfileDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Local storage bindings: one Room database, its DAOs and the DataStore-backed session. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        AppDatabase.getInstance(context)

    @Provides
    fun provideUserDao(database: AppDatabase): UserDao = database.userDao()

    @Provides
    fun provideBirthdayEventDao(database: AppDatabase): BirthdayEventDao =
        database.birthdayEventDao()

    @Provides
    fun provideGiftEntityDao(database: AppDatabase): GiftEntityDao = database.giftEntityDao()

    @Provides
    fun provideOrderDao(database: AppDatabase): OrderDao = database.orderDao()

    @Provides
    fun provideUserProfileDao(database: AppDatabase): UserProfileDao = database.userProfileDao()

    @Provides
    @Singleton
    fun provideSessionStore(@ApplicationContext context: Context): SessionStore =
        SessionStore(context)
}
