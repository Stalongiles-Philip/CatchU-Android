package com.catchu.app.core.network.fake

import com.catchu.app.core.network.model.City
import com.catchu.app.core.network.model.Friend
import com.catchu.app.core.network.model.IdentityProvider
import com.catchu.app.core.network.model.Meeting
import com.catchu.app.core.network.model.MeetingParticipant
import com.catchu.app.core.network.model.MeetingStatus
import com.catchu.app.core.network.model.Notification
import com.catchu.app.core.network.model.NotificationType
import com.catchu.app.core.network.model.ParticipantRole
import com.catchu.app.core.network.model.ProposalStatus
import com.catchu.app.core.network.model.RsvpStatus
import com.catchu.app.core.network.model.SyncSource
import com.catchu.app.core.network.model.SyncSource.CONTACTS
import com.catchu.app.core.network.model.SyncSource.FACEBOOK
import com.catchu.app.core.network.model.SyncSource.GOOGLE
import com.catchu.app.core.network.model.TimeProposal
import com.catchu.app.core.network.model.User
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

private const val TIME_ZONE = "Asia/Kolkata"

/** Invented people and places. Meeting times are relative to when the fake starts. */
@Suppress("MagicNumber", "LongMethod") // Plain sample data.
internal object SeedData {
    const val ME_ID = "user-me"

    private val bengaluru = city("bengaluru", "Bengaluru", "Karnataka")
    private val chennai = city("chennai", "Chennai", "Tamil Nadu")
    private val mumbai = city("mumbai", "Mumbai", "Maharashtra")
    private val hyderabad = city("hyderabad", "Hyderabad", "Telangana")

    val cities: List<City> = listOf(
        bengaluru,
        chennai,
        mumbai,
        hyderabad,
        city("ahmedabad", "Ahmedabad", "Gujarat"),
        city("bhopal", "Bhopal", "Madhya Pradesh"),
        city("bhubaneswar", "Bhubaneswar", "Odisha"),
        city("chandigarh", "Chandigarh", "Chandigarh"),
        city("coimbatore", "Coimbatore", "Tamil Nadu"),
        city("delhi", "Delhi", "Delhi"),
        city("goa", "Panaji", "Goa"),
        city("jaipur", "Jaipur", "Rajasthan"),
        city("kochi", "Kochi", "Kerala"),
        city("kolkata", "Kolkata", "West Bengal"),
        city("lucknow", "Lucknow", "Uttar Pradesh"),
        city("madurai", "Madurai", "Tamil Nadu"),
        city("mysuru", "Mysuru", "Karnataka"),
        city("pune", "Pune", "Maharashtra"),
        City("city-london", "London", "England", "GB"),
        City("city-singapore", "Singapore", countryCode = "SG")
    )

    val me = User(
        id = ME_ID,
        displayName = "Demo User",
        phoneNumber = FakeCatchUApi.DEMO_PHONE_NUMBER,
        email = "demo@example.com",
        city = bengaluru,
        onboardingCompleted = true,
        identities = listOf(IdentityProvider.PHONE)
    )

    private val ananya = friend("ananya", "Ananya Iyer", bengaluru, CONTACTS, GOOGLE)
    private val karthik = friend("karthik", "Karthik Nair", bengaluru, CONTACTS)
    private val priya = friend("priya", "Priya Sharma", bengaluru, CONTACTS, GOOGLE, FACEBOOK)
    private val rahul = friend("rahul", "Rahul Verma", bengaluru, FACEBOOK)

    val friends: List<Friend> = listOf(
        ananya,
        karthik,
        priya,
        rahul,
        friend("deepa", "Deepa Menon", bengaluru, GOOGLE),
        friend("farhan", "Farhan Ali", bengaluru, CONTACTS, FACEBOOK),
        friend("grace", "Grace Thomas", bengaluru, CONTACTS),
        friend("arjun", "Arjun Reddy", hyderabad, CONTACTS),
        friend("lakshmi", "Lakshmi Krishnan", chennai, CONTACTS, GOOGLE),
        friend("neha", "Neha Kapoor", mumbai, FACEBOOK),
        friend("vikram", "Vikram Joshi", mumbai, CONTACTS, GOOGLE),
        // Has not chosen a city yet.
        friend("zoya", "Zoya Khan", null, GOOGLE)
    )

    fun meetings(now: Instant): List<Meeting> {
        val thisHour = now.truncatedTo(ChronoUnit.HOURS)
        return listOf(
            Meeting(
                id = "meeting-coffee",
                title = "Coffee catch-up",
                startsAt = thisHour.plus(Duration.ofDays(1)),
                timeZone = TIME_ZONE,
                placeName = "Cubbon Park",
                status = MeetingStatus.CONFIRMED,
                participants = organizedByMe(
                    priya.asInvitee(RsvpStatus.ACCEPTED),
                    rahul.asInvitee(RsvpStatus.PENDING)
                ),
                proposals = emptyList(),
                version = 2
            ),
            Meeting(
                id = "meeting-dinner",
                title = "Dinner at Ananya's",
                startsAt = thisHour.plus(Duration.ofDays(3)),
                timeZone = TIME_ZONE,
                placeName = "Indiranagar",
                notes = "Bring a dessert",
                status = MeetingStatus.CONFIRMED,
                participants = listOf(
                    ananya.asInvitee(RsvpStatus.ACCEPTED).copy(role = ParticipantRole.ORGANIZER),
                    meAs(ParticipantRole.INVITEE, RsvpStatus.PENDING),
                    karthik.asInvitee(RsvpStatus.ACCEPTED)
                ),
                proposals = emptyList(),
                version = 2
            ),
            Meeting(
                id = "meeting-badminton",
                title = "Weekend badminton",
                startsAt = thisHour.plus(Duration.ofDays(6)),
                timeZone = TIME_ZONE,
                status = MeetingStatus.PROPOSED,
                participants = organizedByMe(karthik.asInvitee(RsvpStatus.MAYBE)),
                proposals = listOf(
                    TimeProposal(
                        id = "proposal-badminton",
                        proposedByUserId = karthik.id,
                        startsAt = thisHour.plus(Duration.ofDays(7)),
                        note = "Sunday works better for me",
                        status = ProposalStatus.PENDING
                    )
                ),
                version = 3
            ),
            Meeting(
                id = "meeting-movie",
                title = "Movie night",
                startsAt = thisHour.plus(Duration.ofDays(2)),
                timeZone = TIME_ZONE,
                status = MeetingStatus.CANCELLED,
                participants = organizedByMe(rahul.asInvitee(RsvpStatus.DECLINED)),
                proposals = emptyList(),
                version = 3
            ),
            Meeting(
                id = "meeting-lunch",
                title = "Team lunch",
                startsAt = thisHour.minus(Duration.ofDays(5)),
                timeZone = TIME_ZONE,
                placeName = "Koramangala",
                status = MeetingStatus.COMPLETED,
                participants = organizedByMe(priya.asInvitee(RsvpStatus.ACCEPTED)),
                proposals = emptyList(),
                version = 4
            )
        )
    }

    fun notifications(now: Instant): List<Notification> = listOf(
        Notification(
            id = "notification-proposal",
            type = NotificationType.MEETING_TIME_PROPOSED,
            title = "New time proposed",
            body = "Karthik suggested another time for Weekend badminton",
            meetingId = "meeting-badminton",
            createdAt = now.minus(Duration.ofMinutes(20))
        ),
        Notification(
            id = "notification-invite",
            type = NotificationType.MEETING_INVITE,
            title = "You're invited",
            body = "Ananya invited you to Dinner at Ananya's",
            meetingId = "meeting-dinner",
            createdAt = now.minus(Duration.ofHours(3))
        ),
        Notification(
            id = "notification-rsvp",
            type = NotificationType.MEETING_RSVP,
            title = "Priya is coming",
            body = "Priya accepted Coffee catch-up",
            meetingId = "meeting-coffee",
            createdAt = now.minus(Duration.ofDays(1))
        ),
        Notification(
            id = "notification-joined",
            type = NotificationType.FRIEND_JOINED,
            title = "A friend joined Catch U",
            body = "Grace is in Bengaluru too",
            friendId = "friend-grace",
            createdAt = now.minus(Duration.ofDays(2))
        )
    )

    private fun city(id: String, name: String, region: String) = City("city-$id", name, region, countryCode = "IN")

    private fun friend(id: String, name: String, city: City?, vararg sources: SyncSource) =
        Friend(id = "friend-$id", displayName = name, city = city, sources = sources.toList(), hidden = false)

    private fun meAs(role: ParticipantRole, rsvp: RsvpStatus) =
        MeetingParticipant(userId = ME_ID, displayName = me.displayName.orEmpty(), role = role, rsvp = rsvp)

    private fun organizedByMe(vararg invitees: MeetingParticipant): List<MeetingParticipant> =
        listOf(meAs(ParticipantRole.ORGANIZER, RsvpStatus.ACCEPTED)) + invitees
}

internal fun Friend.asInvitee(rsvp: RsvpStatus = RsvpStatus.PENDING) = MeetingParticipant(
    userId = id,
    displayName = displayName,
    avatarUrl = avatarUrl,
    role = ParticipantRole.INVITEE,
    rsvp = rsvp
)
