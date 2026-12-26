@file:UseSerializers(InstantSerializer::class)

package com.catchu.app.core.network.model

import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

/** Query parameter: Retrofit sends [toString], so it has to return the value from the spec. */
enum class MeetingPeriod(private val wireName: String) {
    UPCOMING("upcoming"),
    PAST("past");

    override fun toString(): String = wireName
}

@Serializable
enum class MeetingStatus { PROPOSED, CONFIRMED, COMPLETED, CANCELLED }

@Serializable
enum class ParticipantRole { ORGANIZER, INVITEE }

@Serializable
enum class RsvpStatus { PENDING, ACCEPTED, DECLINED, MAYBE }

@Serializable
enum class RsvpAnswer { ACCEPTED, DECLINED, MAYBE }

@Serializable
enum class ProposalStatus { PENDING, ACCEPTED, REJECTED }

@Serializable
data class MeetingParticipant(
    val userId: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val role: ParticipantRole,
    val rsvp: RsvpStatus
)

@Serializable
data class TimeProposal(
    val id: String,
    val proposedByUserId: String,
    val startsAt: Instant,
    val note: String? = null,
    val status: ProposalStatus
)

@Serializable
data class Meeting(
    val id: String,
    val title: String,
    val startsAt: Instant,
    val timeZone: String,
    val placeName: String? = null,
    val notes: String? = null,
    val status: MeetingStatus,
    val participants: List<MeetingParticipant>,
    val proposals: List<TimeProposal>,
    val version: Int
)

@Serializable
data class CreateMeetingRequest(
    val title: String,
    val startsAt: Instant,
    val timeZone: String,
    val placeName: String? = null,
    val notes: String? = null,
    val inviteeIds: List<String>
)

/** [version] is the one last read, so the server can detect conflicting edits. Null fields stay unchanged. */
@Serializable
data class UpdateMeetingRequest(
    val version: Int,
    val title: String? = null,
    val startsAt: Instant? = null,
    val timeZone: String? = null,
    val placeName: String? = null,
    val notes: String? = null
)

@Serializable
data class UpdateRsvpRequest(val answer: RsvpAnswer)

@Serializable
data class ProposeTimeRequest(val startsAt: Instant, val note: String? = null)
