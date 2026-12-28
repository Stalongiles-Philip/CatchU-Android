package com.catchu.app.core.network

import com.catchu.app.core.network.model.PhoneSignInRequest
import com.catchu.app.core.session.Session
import com.catchu.app.testing.InMemoryDataStore
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val ME = """{"id":"user-1","onboardingCompleted":true,"identities":["PHONE"]}"""

/** Runs the `prod` network stack against a local server that accepts one access and one refresh token at a time. */
class SessionNetworkTest {
    private val expired = Session("user-1", "access-1", "refresh-1", onboardingCompleted = true)
    private val refreshed = expired.copy(accessToken = "access-2", refreshToken = "refresh-2")
    private val store = InMemoryDataStore<Session?>(expired)

    /** Method, path and bearer token of every request, in order. */
    private val requests = CopyOnWriteArrayList<String>()

    @Volatile private var validToken = "access-2"

    @Volatile private var onRefresh: () -> MockResponse = { tokens("access-2", "refresh-2") }

    private val server = MockWebServer()
    private lateinit var api: CatchUApi

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val token = request.headers["Authorization"]
                requests += "${request.method} ${request.target} $token"
                return when {
                    request.target == "/v1/auth/refresh" -> onRefresh()
                    request.target == "/v1/auth/phone" -> response(401)
                    token == "Bearer $validToken" -> response(200, ME)
                    else -> response(401)
                }
            }
        }
        server.start()
        api = createSessionCatchUApi(server.url("/").toString(), store, logBodies = false)
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `sends the token only to endpoints that need it`() = runBlocking {
        validToken = "access-1"

        assertTrue(api.getMe() is NetworkResult.Success)
        // A 401 from a sign-in endpoint is an answer, not an expired session: no refresh follows.
        assertEquals(NetworkResult.HttpError(401, problem = null), api.signInWithPhone(PhoneSignInRequest("token")))

        assertEquals(listOf("GET /v1/me Bearer access-1", "POST /v1/auth/phone null"), requests)
    }

    @Test
    fun `never sends the token with requests made outside the API`() {
        val client = OkHttpClient.Builder().addInterceptor(AuthInterceptor(store)).build()

        client.newCall(Request.Builder().url(server.url("/upload")).build()).execute().close()

        assertEquals(listOf("GET /upload null"), requests)
    }

    @Test
    fun `refreshes an expired token and repeats the request`() = runBlocking {
        assertTrue(api.getMe() is NetworkResult.Success)

        assertEquals(
            listOf("GET /v1/me Bearer access-1", "POST /v1/auth/refresh null", "GET /v1/me Bearer access-2"),
            requests
        )
        assertEquals(refreshed, store.value)
    }

    @Test
    fun `requests that expire together share one refresh`() = runBlocking {
        onRefresh = { tokens("access-2", "refresh-2", delayMillis = 200) }

        // More than OkHttp's limit of 5 per host: all slots are taken by requests waiting for the refresh.
        val results = withTimeout(10.seconds) { List(10) { async { api.getMe() } }.awaitAll() }

        assertTrue(results.all { it is NetworkResult.Success })
        assertEquals(1, refreshCount())
    }

    @Test
    fun `a rejected refresh token signs the user out`() = runBlocking {
        onRefresh = { response(401) }

        assertEquals(NetworkResult.HttpError(401, problem = null), api.getMe())
        assertNull(store.value)

        // Without a session there is nothing left to refresh.
        assertEquals(NetworkResult.HttpError(401, problem = null), api.getMe())
        assertEquals(1, refreshCount())
        assertEquals("GET /v1/me null", requests.last())
    }

    @Test
    fun `a failing server does not sign the user out`() = runBlocking {
        onRefresh = { response(503) }

        assertTrue(api.getMe() is NetworkResult.NetworkError)
        assertEquals(expired, store.value)

        onRefresh = { tokens("access-2", "refresh-2") }
        assertTrue(api.getMe() is NetworkResult.Success)
    }

    @Test
    fun `gives up when the new token is rejected too`() = runBlocking {
        validToken = "none"

        assertEquals(NetworkResult.HttpError(401, problem = null), api.getMe())
        assertEquals(1, refreshCount())
        assertEquals(refreshed, store.value)
    }

    @Test
    fun `signing out during a refresh does not bring the session back`() = runBlocking {
        onRefresh = {
            runBlocking { store.updateData { null } }
            tokens("access-2", "refresh-2")
        }

        assertEquals(NetworkResult.HttpError(401, problem = null), api.getMe())
        assertNull(store.value)
    }

    @Test
    fun `finishing onboarding during a refresh keeps the new tokens`() = runBlocking {
        // The old refresh token is spent once the server answers, so dropping the new one would end the session.
        store.updateData { expired.copy(onboardingCompleted = false) }
        onRefresh = {
            runBlocking { store.updateData { it?.copy(onboardingCompleted = true) } }
            tokens("access-2", "refresh-2")
        }

        assertTrue(api.getMe() is NetworkResult.Success)
        assertEquals(refreshed, store.value)
        assertEquals(1, refreshCount())
    }

    @Test
    fun `a request is not repeated as another user`() = runBlocking {
        val other = Session("user-2", "access-2", "refresh-9", onboardingCompleted = true)
        onRefresh = {
            runBlocking { store.updateData { other } }
            tokens("access-3", "refresh-3")
        }

        assertEquals(NetworkResult.HttpError(401, problem = null), api.getMe())
        assertEquals(other, store.value)
        assertTrue(requests.none { "access-2" in it || "access-3" in it })
    }

    private fun refreshCount() = requests.count { "/v1/auth/refresh" in it }

    private fun tokens(access: String, refresh: String, delayMillis: Long = 0) = response(
        200,
        """{"accessToken":"$access","refreshToken":"$refresh","expiresInSeconds":900}""",
        delayMillis
    )

    private fun response(status: Int, body: String = "", delayMillis: Long = 0) = MockResponse.Builder()
        .code(status)
        .setHeader("Content-Type", "application/json")
        .body(body)
        .headersDelay(delayMillis, TimeUnit.MILLISECONDS)
        .build()
}
