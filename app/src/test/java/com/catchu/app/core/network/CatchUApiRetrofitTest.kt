package com.catchu.app.core.network

import com.catchu.app.core.network.model.AvatarContentType
import com.catchu.app.core.network.model.AvatarUploadRequest
import com.catchu.app.core.network.model.CreateMeetingRequest
import com.catchu.app.core.network.model.FieldError
import com.catchu.app.core.network.model.FriendScope
import com.catchu.app.core.network.model.MeetingPeriod
import com.catchu.app.core.network.model.NotificationType
import com.catchu.app.core.network.model.PhoneSignInRequest
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.SyncSource
import com.catchu.app.core.network.model.UpdateConsentRequest
import com.catchu.app.core.network.model.UpdateMeRequest
import java.time.Instant
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Runs the real Retrofit stack against a local HTTP server. */
class CatchUApiRetrofitTest {
    private val server = MockWebServer()
    private lateinit var api: CatchUApi

    @Before
    fun setUp() {
        server.start()
        api = createCatchUApi(server.url("/").toString(), createOkHttpClient(logBodies = false))
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `reads a page and ignores fields it does not know`() = runBlocking {
        respond(
            200,
            """{"items":[{"id":"f1","displayName":"Priya","sources":["CONTACTS"],"hidden":false,"later":1}],
               "nextCursor":"abc"}"""
        )

        val page = api.getFriends(FriendScope.CITY, cursor = "a b", limit = 10).success()

        assertEquals("Priya", page.items.single().displayName)
        assertNull(page.items.single().city)
        assertEquals("abc", page.nextCursor)
        assertEquals("GET /v1/friends?scope=city&cursor=a%20b&limit=10", server.takeRequest().line())
    }

    @Test
    fun `leaves out optional parameters and null fields`() = runBlocking {
        respond(200, """{"items":[]}""")
        respond(200, """{"id":"me","onboardingCompleted":false,"identities":["PHONE"]}""")

        api.getMeetings(MeetingPeriod.PAST).success()
        api.updateMe(UpdateMeRequest(displayName = "Asha")).success()

        assertEquals("GET /v1/meetings?period=past", server.takeRequest().line())
        val patch = server.takeRequest()
        assertEquals("PATCH /v1/me", patch.line())
        assertEquals("""{"displayName":"Asha"}""", patch.body?.utf8())
    }

    @Test
    fun `writes timestamps, enums and path values as the contract defines them`() = runBlocking {
        respond(400, "")
        respond(400, "")
        respond(200, """{"source":"GOOGLE","granted":true,"updatedAt":"2026-12-15T08:00:00Z"}""")

        api.createMeeting(
            CreateMeetingRequest(
                title = "Tea",
                startsAt = Instant.parse("2026-12-20T13:30:00Z"),
                timeZone = "Asia/Kolkata",
                inviteeIds = listOf("f1")
            )
        )
        api.createAvatarUpload(AvatarUploadRequest(AvatarContentType.PNG, sizeBytes = 10))
        val consent = api.updateConsent(SyncSource.GOOGLE, UpdateConsentRequest(granted = true)).success()

        assertEquals(
            """{"title":"Tea","startsAt":"2026-12-20T13:30:00Z","timeZone":"Asia/Kolkata","inviteeIds":["f1"]}""",
            server.takeRequest().body?.utf8()
        )
        assertEquals("""{"contentType":"image/png","sizeBytes":10}""", server.takeRequest().body?.utf8())
        assertEquals("PUT /v1/me/consents/GOOGLE", server.takeRequest().line())
        assertEquals(Instant.parse("2026-12-15T08:00:00Z"), consent.updatedAt)
    }

    @Test
    fun `accepts 204 without a body`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(204).build())

        assertEquals(NetworkResult.Success(Unit), api.hideFriend("f1"))
    }

    @Test
    fun `reads an unknown notification type as UNKNOWN`() = runBlocking {
        respond(
            200,
            """{"items":[{"id":"n","type":"FROM_THE_FUTURE","title":"t","body":"b",
               "createdAt":"2026-12-15T08:00:00Z"}]}"""
        )

        assertEquals(NotificationType.UNKNOWN, api.getNotifications().success().items.single().type)
    }

    @Test
    fun `maps a problem response to HttpError`() = runBlocking {
        respond(
            429,
            """{"title":"Slow down","status":429,"code":"RATE_LIMITED","retryAfterSeconds":12,
               "errors":[{"field":"idToken","message":"too often"}]}""",
            contentType = "application/problem+json"
        )

        val error = api.signInWithPhone(PhoneSignInRequest("firebase-id-token")) as NetworkResult.HttpError

        assertEquals(429, error.status)
        assertEquals(ProblemCode.RATE_LIMITED, error.problem?.code)
        assertEquals(12, error.problem?.retryAfterSeconds)
        assertEquals(listOf(FieldError("idToken", "too often")), error.problem?.errors)
    }

    @Test
    fun `maps an error page that is not a problem to HttpError without details`() = runBlocking {
        respond(502, "<html>Bad gateway</html>", contentType = "text/html")

        assertEquals(NetworkResult.HttpError(502, problem = null), api.getMe())
    }

    @Test
    fun `maps an unreadable success body to UnexpectedError`() = runBlocking {
        respond(200, """{"unexpected":true}""")

        assertTrue(api.getMe() is NetworkResult.UnexpectedError)
    }

    @Test
    fun `maps a connection failure to NetworkError`() = runBlocking {
        server.close()

        assertTrue(api.getMe() is NetworkResult.NetworkError)
    }

    private fun respond(status: Int, body: String, contentType: String = "application/json") = server.enqueue(
        MockResponse.Builder().code(status).setHeader("Content-Type", contentType).body(body).build()
    )

    private fun mockwebserver3.RecordedRequest.line() = "$method $target"

    private fun <T> NetworkResult<T>.success(): T = (this as NetworkResult.Success).data
}
