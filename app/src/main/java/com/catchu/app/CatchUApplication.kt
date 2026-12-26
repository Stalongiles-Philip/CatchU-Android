package com.catchu.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Hilt's entry point: generates the app-wide dependency container. */
@HiltAndroidApp
class CatchUApplication : Application()
