@file:UseSerializers(InstantSerializer::class)

package com.catchu.app.core.network.model

import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

@Serializable
data class PhoneContactsSyncRequest(val phoneHashes: List<String>, val removedPhoneHashes: List<String> = emptyList())

@Serializable
data class PhoneContactsSyncResult(val receivedCount: Int, val matchedCount: Int)

@Serializable
data class GoogleContactsSyncRequest(val serverAuthCode: String)

@Serializable
data class FacebookFriendsSyncRequest(val accessToken: String)

@Serializable
enum class SyncState { NEVER_SYNCED, IN_PROGRESS, SUCCEEDED, FAILED }

@Serializable
data class SourceSyncStatus(
    val source: SyncSource,
    val state: SyncState,
    val matchedCount: Int,
    val lastSyncedAt: Instant? = null
)

/** Query parameter: Retrofit sends [toString], so it has to return the value from the spec. */
enum class FriendScope(private val wireName: String) {
    CITY("city"),
    ALL("all");

    override fun toString(): String = wireName
}

@Serializable
data class Friend(
    val id: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val city: City? = null,
    val sources: List<SyncSource>,
    val hidden: Boolean
)
