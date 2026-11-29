package com.smartgiftcalendar.app

import android.app.Application
import android.content.Context
import com.smartgiftcalendar.app.data.AppContainer

/** Application entry point that owns the manual dependency container. */
class SmartGiftApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Returns the app's dependency container. */
val Context.appContainer: AppContainer
    get() = (applicationContext as SmartGiftApplication).container
