package com.catchu.app.core.network.fake

import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.CreateMeetingRequest
import com.catchu.app.core.network.model.FriendScope
import com.catchu.app.core.network.model.GoogleContactsSyncRequest
import com.catchu.app.core.network.model.GoogleSignInRequest
import com.catchu.app.core.network.model.IdentityProvider
import com.catchu.app.core.network.model.MeetingPeriod
import com.catchu.app.core.network.model.MeetingStatus
import com.catchu.app.core.network.model.PhoneContactsSyncRequest
import com.catchu.app.core.network.model.PhoneSignInRequest
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.ProposalStatus
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.network.model.RsvpAnswer
import com.catchu.app.core.network.model.RsvpStatus
import com.catchu.app.core.network.model.SyncSource
import com.catchu.app.core.network.model.SyncState
import com.catchu.app.core.network.model.UpdateConsentRequest
import com.catchu.app.core.network.model.UpdateMeRequest
import com.catchu.app.core.network.model.UpdateMeetingRequest
import com.catchu.app.core.network.model.UpdateRsvpRequest
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeCatchUApiTest {
    private val clock = MutableClock(Instant.parse("2026-12-15T06:30:00Z"))
    private val api = FakeCatchUApi(clock, latency = 400.milliseconds)

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `every call takes the configured latency`() = runTest {
        api.getMe()
        assertEquals(400, currentTime)
    }

    @Test
    fun `a new number signs up, picks a name and finishes onboarding without a city`() = runTest {
        val session = signIn("+14155550123")
        assertTrue(session.isNewUser)
        assertFalse(session.user.onboardingCompleted)
        assertNull(session.user.displayName)
        assertEquals(emptyList<Any>(), api.getFriends(FriendScope.CITY).success().items)

        val noName = api.updateMe(UpdateMeRequest(onboardingCompleted = true))
        assertEquals(ProblemCode.VALIDATION_FAILED, noName.problemCode())
        assertEquals(
            ProblemCode.VALIDATION_FAILED,
            api.updateMe(UpdateMeRequest(displayName = "x".repeat(26))).problemCode()
        )
        assertFalse(api.updateMe(UpdateMeRequest(displayName = " Asha ")).success().onboardingCompleted)
        val done = api.updateMe(UpdateMeRequest(onboardingCompleted = true)).success()
        assertTrue(done.onboardingCompleted)
        assertEquals("Asha", done.displayName)
        assertNull(done.city)
        assertEquals(
            ProblemCode.VALIDATION_FAILED,
            api.updateMe(UpdateMeRequest(onboardingCompleted = false)).problemCode()
        )

        val city = api.searchCities("chen").success().items.single()
        assertTrue(api.updateMe(UpdateMeRequest(cityId = city.id)).success().onboardingCompleted)
        assertEquals(
            listOf("Lakshmi Krishnan"),
            api.getFriends(FriendScope.CITY).success().items.map {
                it.displayName
            }
        )
    }

    @Test
    fun `the demo number and social sign-in open the seeded account`() = runTest {
        assertFalse(signIn(FakeCatchUApi.DEMO_PHONE_NUMBER).isNewUser)
        assertTrue(api.signInWithGoogle(GoogleSignInRequest("token")).success().user.onboardingCompleted)
    }

    @Test
    fun `the same number signs in to the same account, which does not show the number`() = runTest {
        val first = signIn("+14155550123")
        val again = signIn("+14155550123")

        assertFalse(again.isNewUser)
        assertEquals(first.user, again.user)
        assertNull(again.user.phoneNumber)
        assertEquals(listOf(IdentityProvider.PHONE), again.user.identities)
    }

    @Test
    fun `phone sign-in takes only the tokens the fake verifier hands out`() = runTest {
        assertEquals(ProblemCode.VALIDATION_FAILED, api.signInWithPhone(PhoneSignInRequest("")).problemCode())
        assertEquals(ProblemCode.UNAUTHORIZED, api.signInWithPhone(PhoneSignInRequest("forged")).problemCode())
        assertEquals(
            ProblemCode.UNAUTHORIZED,
            api.signInWithPhone(PhoneSignInRequest(FakeCatchUApi.phoneIdToken("12345"))).problemCode()
        )
    }

    @Test
    fun `refresh tokens work once and stop after logout`() = runTest {
        val first = signIn(FakeCatchUApi.DEMO_PHONE_NUMBER).tokens
        val second = api.refreshTokens(RefreshTokenRequest(first.refreshToken)).success()
        assertEquals(
            ProblemCode.UNAUTHORIZED,
            api.refreshTokens(RefreshTokenRequest(first.refreshToken)).problemCode()
        )
        api.logoutAll().success()
        assertEquals(
            ProblemCode.UNAUTHORIZED,
            api.refreshTokens(RefreshTokenRequest(second.refreshToken)).problemCode()
        )
    }

    @Test
    fun `sync needs consent, and revoking clears the result`() = runTest {
        val batch = PhoneContactsSyncRequest(List(3) { "ab".repeat(32) })
        assertEquals(ProblemCode.CONSENT_REQUIRED, api.syncPhoneContacts(batch).problemCode())

        SyncSource.entries.forEach { api.updateConsent(it, UpdateConsentRequest(granted = true)).success() }
        assertEquals(3, api.syncPhoneContacts(batch).success().matchedCount)
        assertEquals(SyncState.IN_PROGRESS, api.syncGoogleContacts(GoogleContactsSyncRequest("code")).success().state)
        assertEquals(SyncState.SUCCEEDED, syncState(SyncSource.GOOGLE))

        api.updateConsent(SyncSource.GOOGLE, UpdateConsentRequest(granted = false)).success()
        assertEquals(SyncState.NEVER_SYNCED, syncState(SyncSource.GOOGLE))
        assertEquals(SyncState.SUCCEEDED, syncState(SyncSource.CONTACTS))
    }

    @Test
    fun `friends are paged without gaps or repeats`() = runTest {
        val all = api.getFriends(FriendScope.ALL).success()
        assertNull(all.nextCursor)

        val paged = buildList {
            var cursor: String? = null
            do {
                val page = api.getFriends(FriendScope.ALL, cursor, limit = 5).success()
                addAll(page.items)
                cursor = page.nextCursor
            } while (cursor != null)
        }
        assertEquals(all.items, paged)
        assertEquals(
            ProblemCode.VALIDATION_FAILED,
            api.getFriends(FriendScope.ALL, cursor = "bad").problemCode()
        )
    }

    @Test
    fun `hidden and blocked friends leave the list, and blocked ones cannot be opened or invited`() = runTest {
        api.hideFriend("friend-priya").success()
        api.blockFriend("friend-rahul").success()

        val ids = api.getFriends(FriendScope.ALL).success().items.map { it.id }
        assertFalse("friend-priya" in ids || "friend-rahul" in ids)
        assertTrue(api.getFriend("friend-priya").success().hidden)
        assertEquals(ProblemCode.NOT_FOUND, api.getFriend("friend-rahul").problemCode())
        assertEquals(ProblemCode.VALIDATION_FAILED, api.createMeeting(newMeeting("friend-rahul")).problemCode())

        api.unblockFriend("friend-rahul").success()
        assertEquals("Rahul Verma", api.getFriend("friend-rahul").success().displayName)
    }

    @Test
    fun `seeded meetings are split into upcoming and past`() = runTest {
        assertEquals(
            listOf("meeting-coffee", "meeting-dinner", "meeting-badminton"),
            api.getMeetings(MeetingPeriod.UPCOMING).success().items.map { it.id }
        )
        assertEquals(
            listOf("meeting-movie", "meeting-lunch"),
            api.getMeetings(MeetingPeriod.PAST).success().items.map { it.id }
        )

        clock.advance(Duration.ofDays(2))
        assertEquals(MeetingStatus.COMPLETED, api.getMeeting("meeting-coffee").success().status)
    }

    @Test
    fun `a created meeting can be edited, rescheduled and cancelled by its organizer`() = runTest {
        val created = api.createMeeting(newMeeting("friend-priya")).success()
        assertEquals(MeetingStatus.PROPOSED, created.status)

        val renamed = api.updateMeeting(created.id, UpdateMeetingRequest(created.version, title = "Chai")).success()
        assertEquals("Chai", renamed.title)
        assertEquals(
            ProblemCode.VERSION_CONFLICT,
            api.updateMeeting(created.id, UpdateMeetingRequest(created.version, title = "Late")).problemCode()
        )

        assertEquals(MeetingStatus.CANCELLED, api.cancelMeeting(created.id).success().status)
        assertEquals(ProblemCode.INVALID_STATE, api.cancelMeeting(created.id).problemCode())
    }

    @Test
    fun `rescheduling asks every invitee again`() = runTest {
        val coffee = api.getMeeting("meeting-coffee").success()
        assertEquals(MeetingStatus.CONFIRMED, coffee.status)

        val moved = api.updateMeeting(
            coffee.id,
            UpdateMeetingRequest(coffee.version, startsAt = coffee.startsAt.plus(Duration.ofHours(1)))
        ).success()

        assertEquals(MeetingStatus.PROPOSED, moved.status)
        assertTrue(moved.participants.drop(1).all { it.rsvp == RsvpStatus.PENDING })
    }

    @Test
    fun `invitees answer, organizers do not`() = runTest {
        val accept = UpdateRsvpRequest(RsvpAnswer.ACCEPTED)
        val dinner = api.updateRsvp("meeting-dinner", accept).success()
        assertEquals(RsvpStatus.ACCEPTED, dinner.participants.single { it.userId == SeedData.ME_ID }.rsvp)

        assertEquals(ProblemCode.FORBIDDEN, api.updateRsvp("meeting-coffee", accept).problemCode())
        assertEquals(ProblemCode.FORBIDDEN, api.cancelMeeting("meeting-dinner").problemCode())
    }

    @Test
    fun `accepting a proposal moves the meeting and confirms the proposer`() = runTest {
        val before = api.getMeeting("meeting-badminton").success()
        val proposal = before.proposals.single()

        val after = api.acceptProposal(before.id, proposal.id).success()

        assertEquals(proposal.startsAt, after.startsAt)
        assertEquals(MeetingStatus.CONFIRMED, after.status)
        assertEquals(ProposalStatus.ACCEPTED, after.proposals.single().status)
        assertEquals(ProblemCode.INVALID_STATE, api.rejectProposal(before.id, proposal.id).problemCode())
    }

    private suspend fun signIn(number: String) =
        api.signInWithPhone(PhoneSignInRequest(FakeCatchUApi.phoneIdToken(number))).success()

    private suspend fun syncState(source: SyncSource) =
        api.getSyncStatus().success().items.single { it.source == source }.state

    private fun newMeeting(vararg inviteeIds: String) = CreateMeetingRequest(
        title = "Tea",
        startsAt = clock.instant().plus(Duration.ofDays(1)),
        timeZone = "Asia/Kolkata",
        inviteeIds = inviteeIds.toList()
    )

    private fun <T> NetworkResult<T>.success(): T = (this as NetworkResult.Success).data

    private fun NetworkResult<*>.problemCode(): String? = (this as NetworkResult.HttpError).problem?.code
}

private class MutableClock(private var now: Instant) : Clock() {
    fun advance(duration: Duration) {
        now = now.plus(duration)
    }

    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
