package com.catchu.app

import android.app.Application
import com.catchu.app.core.common.CurrentActivity
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Hilt's entry point: generates the app-wide dependency container. */
@HiltAndroidApp
class CatchUApplication : Application() {
    @Inject
    lateinit var currentActivity: CurrentActivity

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(currentActivity)
    }
}
