package com.smartgiftcalendar.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point.
 *
 * [HiltAndroidApp] generates the application-level Hilt component, so every dependency the app
 * needs is provided from the modules in `di` instead of a hand-written container.
 */
@HiltAndroidApp
class MainApplication : Application()
