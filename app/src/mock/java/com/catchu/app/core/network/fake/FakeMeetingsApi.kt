package com.catchu.app.core.network.fake

import com.catchu.app.core.network.MeetingsApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.CreateMeetingRequest
import com.catchu.app.core.network.model.CursorPage
import com.catchu.app.core.network.model.Meeting
import com.catchu.app.core.network.model.MeetingParticipant
import com.catchu.app.core.network.model.MeetingPeriod
import com.catchu.app.core.network.model.MeetingStatus
import com.catchu.app.core.network.model.ParticipantRole
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.ProposalStatus
import com.catchu.app.core.network.model.ProposeTimeRequest
import com.catchu.app.core.network.model.RsvpAnswer
import com.catchu.app.core.network.model.RsvpStatus
import com.catchu.app.core.network.model.TimeProposal
import com.catchu.app.core.network.model.UpdateMeetingRequest
import com.catchu.app.core.network.model.UpdateRsvpRequest
import java.time.Instant
import java.time.ZoneId

private const val MAX_TITLE_LENGTH = 100
private const val MAX_INVITEES = 20

@Suppress("TooManyFunctions") // One per endpoint, plus helpers.
internal class FakeMeetingsApi(private val backend: FakeBackend) : MeetingsApi {
    override suspend fun getMeetings(
        period: MeetingPeriod,
        cursor: String?,
        limit: Int?
    ): NetworkResult<CursorPage<Meeting>> = backend.respond {
        val (open, closed) = backend.state.meetings.values.map(::current).partition { it.isOpen }
        val meetings = when (period) {
            MeetingPeriod.UPCOMING -> open.sortedBy { it.startsAt }
            MeetingPeriod.PAST -> closed.sortedByDescending { it.startsAt }
        }
        backend.page(meetings, cursor, limit)
    }

    override suspend fun createMeeting(request: CreateMeetingRequest): NetworkResult<Meeting> = backend.respond {
        validate(request.title, request.startsAt, request.timeZone)
        val invitees = request.inviteeIds.distinct().map { id ->
            backend.state.friends[id]?.takeIf { id !in backend.state.blockedFriendIds }
                ?: failValidation("inviteeIds", "must all be friends")
        }
        if (invitees.size !in 1..MAX_INVITEES) failValidation("inviteeIds", "must have 1 to $MAX_INVITEES people")
        val organizer = MeetingParticipant(
            userId = SeedData.ME_ID,
            displayName = backend.state.me.displayName.orEmpty(),
            role = ParticipantRole.ORGANIZER,
            rsvp = RsvpStatus.ACCEPTED
        )
        save(
            Meeting(
                id = backend.nextId("meeting"),
                title = request.title.trim(),
                startsAt = request.startsAt,
                timeZone = request.timeZone,
                placeName = request.placeName,
                notes = request.notes,
                status = MeetingStatus.PROPOSED,
                participants = listOf(organizer) + invitees.map { it.asInvitee() },
                proposals = emptyList(),
                version = 0
            )
        )
    }

    override suspend fun getMeeting(meetingId: String): NetworkResult<Meeting> = backend.respond { find(meetingId) }

    override suspend fun updateMeeting(meetingId: String, request: UpdateMeetingRequest): NetworkResult<Meeting> =
        backend.respond {
            val meeting = findOpen(meetingId, ParticipantRole.ORGANIZER)
            if (request.version != meeting.version) {
                fail(HttpStatus.CONFLICT, ProblemCode.VERSION_CONFLICT, "The meeting was changed in the meantime")
            }
            validate(request.title, request.startsAt, request.timeZone)
            val edited = meeting.copy(
                title = request.title?.trim() ?: meeting.title,
                timeZone = request.timeZone ?: meeting.timeZone,
                placeName = request.placeName ?: meeting.placeName,
                notes = request.notes ?: meeting.notes
            )
            val newStart = request.startsAt?.takeIf { it != meeting.startsAt }
            save(if (newStart == null) edited else edited.rescheduledTo(newStart))
        }

    override suspend fun cancelMeeting(meetingId: String): NetworkResult<Meeting> = backend.respond {
        save(findOpen(meetingId, ParticipantRole.ORGANIZER).copy(status = MeetingStatus.CANCELLED))
    }

    override suspend fun updateRsvp(meetingId: String, request: UpdateRsvpRequest): NetworkResult<Meeting> =
        backend.respond {
            val rsvp = when (request.answer) {
                RsvpAnswer.ACCEPTED -> RsvpStatus.ACCEPTED
                RsvpAnswer.DECLINED -> RsvpStatus.DECLINED
                RsvpAnswer.MAYBE -> RsvpStatus.MAYBE
            }
            val meeting = findOpen(meetingId, ParticipantRole.INVITEE)
            save(meeting.withInviteeRsvps { if (it.userId == SeedData.ME_ID) rsvp else it.rsvp })
        }

    override suspend fun proposeTime(meetingId: String, request: ProposeTimeRequest): NetworkResult<Meeting> =
        backend.respond {
            val meeting = findOpen(meetingId, ParticipantRole.INVITEE)
            requireFuture(request.startsAt)
            val proposal = TimeProposal(
                id = backend.nextId("proposal"),
                proposedByUserId = SeedData.ME_ID,
                startsAt = request.startsAt,
                note = request.note,
                status = ProposalStatus.PENDING
            )
            save(meeting.copy(proposals = meeting.proposals + proposal))
        }

    override suspend fun acceptProposal(meetingId: String, proposalId: String): NetworkResult<Meeting> =
        backend.respond {
            val meeting = findOpen(meetingId, ParticipantRole.ORGANIZER)
            val proposal = meeting.findPendingProposal(proposalId)
            requireFuture(proposal.startsAt)
            save(
                meeting.withProposalStatus(proposalId, ProposalStatus.ACCEPTED)
                    .rescheduledTo(proposal.startsAt, acceptedByUserId = proposal.proposedByUserId)
            )
        }

    override suspend fun rejectProposal(meetingId: String, proposalId: String): NetworkResult<Meeting> =
        backend.respond {
            val meeting = findOpen(meetingId, ParticipantRole.ORGANIZER)
            meeting.findPendingProposal(proposalId)
            save(meeting.withProposalStatus(proposalId, ProposalStatus.REJECTED))
        }

    /** The server completes meetings with a scheduled job; the fake does it whenever one is read. */
    private fun current(meeting: Meeting): Meeting = if (meeting.isOpen &&
        meeting.startsAt <= backend.now
    ) {
        meeting.copy(status = MeetingStatus.COMPLETED)
    } else {
        meeting
    }

    private fun find(meetingId: String): Meeting =
        backend.state.meetings[meetingId]?.let(::current) ?: failNotFound("Meeting")

    private fun findOpen(meetingId: String, requiredRole: ParticipantRole): Meeting {
        val meeting = find(meetingId)
        if (meeting.participants.none { it.userId == SeedData.ME_ID && it.role == requiredRole }) {
            fail(HttpStatus.FORBIDDEN, ProblemCode.FORBIDDEN, "Only the ${requiredRole.name.lowercase()} can do this")
        }
        if (!meeting.isOpen) {
            fail(HttpStatus.CONFLICT, ProblemCode.INVALID_STATE, "The meeting is ${meeting.status.name.lowercase()}")
        }
        return meeting
    }

    private fun save(meeting: Meeting): Meeting =
        meeting.copy(version = meeting.version + 1).also { backend.state.meetings[it.id] = it }

    private fun validate(title: String?, startsAt: Instant?, timeZone: String?) {
        if (title != null && title.trim().length !in 1..MAX_TITLE_LENGTH) {
            failValidation("title", "must be 1 to $MAX_TITLE_LENGTH characters")
        }
        if (startsAt != null) requireFuture(startsAt)
        if (timeZone != null && timeZone !in ZoneId.getAvailableZoneIds()) {
            failValidation("timeZone", "must be an IANA time zone")
        }
    }

    private fun requireFuture(startsAt: Instant) {
        if (startsAt <= backend.now) failValidation("startsAt", "must be in the future")
    }
}

private val Meeting.isOpen: Boolean
    get() = status == MeetingStatus.PROPOSED || status == MeetingStatus.CONFIRMED

private fun Meeting.findPendingProposal(proposalId: String): TimeProposal {
    val proposal = proposals.find { it.id == proposalId } ?: failNotFound("Proposal")
    if (proposal.status != ProposalStatus.PENDING) {
        fail(HttpStatus.CONFLICT, ProblemCode.INVALID_STATE, "The proposal was already answered")
    }
    return proposal
}

private fun Meeting.withProposalStatus(proposalId: String, status: ProposalStatus): Meeting =
    copy(proposals = proposals.map { if (it.id == proposalId) it.copy(status = status) else it })

/** Confirmed while at least one invitee has accepted. */
private fun Meeting.withInviteeRsvps(rsvpOf: (MeetingParticipant) -> RsvpStatus): Meeting {
    val updated = participants.map { if (it.role == ParticipantRole.INVITEE) it.copy(rsvp = rsvpOf(it)) else it }
    val confirmed = updated.any { it.role == ParticipantRole.INVITEE && it.rsvp == RsvpStatus.ACCEPTED }
    return copy(
        participants = updated,
        status = if (confirmed) MeetingStatus.CONFIRMED else MeetingStatus.PROPOSED
    )
}

/** Everyone is asked again, except the person whose proposal was accepted. Open proposals are rejected. */
private fun Meeting.rescheduledTo(newStart: Instant, acceptedByUserId: String? = null): Meeting = copy(
    startsAt = newStart,
    proposals = proposals.map {
        if (it.status == ProposalStatus.PENDING) it.copy(status = ProposalStatus.REJECTED) else it
    }
).withInviteeRsvps { if (it.userId == acceptedByUserId) RsvpStatus.ACCEPTED else RsvpStatus.PENDING }
