@file:UseSerializers(InstantSerializer::class)

package com.catchu.app.core.network.model

import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

@Serializable
enum class NotificationType {
    MEETING_INVITE,
    MEETING_RSVP,
    MEETING_TIME_PROPOSED,
    MEETING_RESCHEDULED,
    MEETING_CANCELLED,
    MEETING_REMINDER,
    FRIEND_JOINED,

    /** Not in the spec: stands in for types added after this app version was released. */
    UNKNOWN
}

@Serializable
data class Notification(
    val id: String,
    val type: NotificationType = NotificationType.UNKNOWN,
    val title: String,
    val body: String,
    val meetingId: String? = null,
    val friendId: String? = null,
    val createdAt: Instant
)
