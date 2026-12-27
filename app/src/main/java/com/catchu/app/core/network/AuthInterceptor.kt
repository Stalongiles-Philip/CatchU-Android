package com.catchu.app.core.network

import androidx.datastore.core.DataStore
import com.catchu.app.core.session.Session
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import retrofit2.Invocation

/** Marks an API function that works without a session: `security: []` in the spec. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Unauthenticated

/** Adds the bearer token to API calls, except those marked [Unauthenticated]. */
class AuthInterceptor(private val sessionStore: DataStore<Session?>) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        // Blocking is fine here: OkHttp runs interceptors on its own background threads.
        val session = if (request.needsSession()) runBlocking { sessionStore.data.first() } else null
        return chain.proceed(session?.let { request.authorizedBy(it) } ?: request)
    }

    /** Requests made outside Retrofit, such as uploads to a presigned URL, must never carry the token. */
    private fun Request.needsSession(): Boolean {
        val apiFunction = tag(Invocation::class.java)?.method()
        return apiFunction != null && !apiFunction.isAnnotationPresent(Unauthenticated::class.java)
    }
}

/** The tag tells [TokenAuthenticator] which session a rejected request was sent with. */
internal fun Request.authorizedBy(session: Session): Request = newBuilder()
    .header("Authorization", "Bearer ${session.accessToken}")
    .tag(Session::class.java, session)
    .build()
