package com.catchu.app.testing

import com.catchu.app.core.network.CatchUApi
import java.lang.reflect.Proxy

/** A [CatchUApi] that fails the test on any call. Delegate to it and override only what a test needs. */
fun unusedApi(): CatchUApi =
    Proxy.newProxyInstance(CatchUApi::class.java.classLoader, arrayOf(CatchUApi::class.java)) { _, method, _ ->
        error("Unexpected call to ${method.name}")
    } as CatchUApi
