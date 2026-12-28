package com.catchu.app.core.common

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The activity on screen, for SDKs that need one: Firebase phone sign-in opens its reCAPTCHA check from it.
 * CatchUApplication registers it at startup. Holds the activity weakly, so it never keeps one alive.
 */
@Singleton
class CurrentActivity @Inject constructor() : Application.ActivityLifecycleCallbacks {
    private var resumed: WeakReference<Activity>? = null
    private val _resumes = MutableSharedFlow<Activity>(extraBufferCapacity = 1)

    /** The activity last resumed, while it exists. */
    val value: Activity? get() = resumed?.get()

    /** Every time an activity comes back to the screen, for example after a page opened from it closes. */
    val resumes: SharedFlow<Activity> = _resumes.asSharedFlow()

    override fun onActivityResumed(activity: Activity) {
        resumed = WeakReference(activity)
        _resumes.tryEmit(activity)
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (resumed?.get() === activity) resumed = null
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
