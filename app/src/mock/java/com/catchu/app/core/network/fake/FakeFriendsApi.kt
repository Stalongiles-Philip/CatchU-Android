package com.catchu.app.core.network.fake

import com.catchu.app.core.network.ContactsApi
import com.catchu.app.core.network.FriendsApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.NotificationsApi
import com.catchu.app.core.network.model.CursorPage
import com.catchu.app.core.network.model.FacebookFriendsSyncRequest
import com.catchu.app.core.network.model.Friend
import com.catchu.app.core.network.model.FriendScope
import com.catchu.app.core.network.model.GoogleContactsSyncRequest
import com.catchu.app.core.network.model.ItemList
import com.catchu.app.core.network.model.Notification
import com.catchu.app.core.network.model.PhoneContactsSyncRequest
import com.catchu.app.core.network.model.PhoneContactsSyncResult
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.SourceSyncStatus
import com.catchu.app.core.network.model.SyncSource
import com.catchu.app.core.network.model.SyncState

private const val MAX_HASHES_PER_BATCH = 1000
private val SHA256_HEX = Regex("^[0-9a-f]{64}$")

/** Seeded friends are always listed; syncing only updates the status and counts. */
internal class FakeContactsApi(private val backend: FakeBackend) : ContactsApi {
    override suspend fun syncPhoneContacts(request: PhoneContactsSyncRequest): NetworkResult<PhoneContactsSyncResult> =
        backend.respond {
            requireConsent(SyncSource.CONTACTS)
            validateHashes("phoneHashes", request.phoneHashes)
            validateHashes("removedPhoneHashes", request.removedPhoneHashes)
            val received = request.phoneHashes.size
            val matched = minOf(received, friendCount(SyncSource.CONTACTS))
            markSynced(SyncSource.CONTACTS, matched)
            PhoneContactsSyncResult(receivedCount = received, matchedCount = matched)
        }

    override suspend fun syncGoogleContacts(request: GoogleContactsSyncRequest): NetworkResult<SourceSyncStatus> =
        backend.respond { startSync(SyncSource.GOOGLE, "serverAuthCode", request.serverAuthCode) }

    override suspend fun syncFacebookFriends(request: FacebookFriendsSyncRequest): NetworkResult<SourceSyncStatus> =
        backend.respond { startSync(SyncSource.FACEBOOK, "accessToken", request.accessToken) }

    override suspend fun getSyncStatus(): NetworkResult<ItemList<SourceSyncStatus>> =
        backend.respond { ItemList(backend.state.syncStatuses.values.toList()) }

    /** Answers IN_PROGRESS like the real server; the next status request sees it finished. */
    private fun startSync(source: SyncSource, field: String, token: String): SourceSyncStatus {
        requireConsent(source)
        if (token.isBlank()) failValidation(field, "must not be blank")
        val before = backend.state.syncStatuses.getValue(source)
        markSynced(source, friendCount(source))
        return before.copy(state = SyncState.IN_PROGRESS)
    }

    private fun markSynced(source: SyncSource, matchedCount: Int) {
        backend.state.syncStatuses[source] =
            SourceSyncStatus(source, SyncState.SUCCEEDED, matchedCount, lastSyncedAt = backend.now)
    }

    private fun friendCount(source: SyncSource): Int = backend.state.friends.values.count { source in it.sources }

    private fun requireConsent(source: SyncSource) {
        if (!backend.state.consents.getValue(source).granted) {
            fail(HttpStatus.FORBIDDEN, ProblemCode.CONSENT_REQUIRED, "Consent for $source is required")
        }
    }

    private fun validateHashes(field: String, hashes: List<String>) {
        if (hashes.size > MAX_HASHES_PER_BATCH) failValidation(field, "must have at most $MAX_HASHES_PER_BATCH items")
        if (!hashes.all(SHA256_HEX::matches)) failValidation(field, "must be lowercase hex SHA-256 hashes")
    }
}

internal class FakeFriendsApi(private val backend: FakeBackend) : FriendsApi {
    override suspend fun getFriends(
        scope: FriendScope,
        cursor: String?,
        limit: Int?
    ): NetworkResult<CursorPage<Friend>> = backend.respond {
        val state = backend.state
        val myCityId = state.me.city?.id
        val visible = state.friends.values
            .filter { !it.hidden && it.id !in state.blockedFriendIds }
            .filter { scope == FriendScope.ALL || (myCityId != null && it.city?.id == myCityId) }
            .sortedBy { it.displayName }
        backend.page(visible, cursor, limit)
    }

    override suspend fun getFriend(friendId: String): NetworkResult<Friend> = backend.respond {
        if (friendId in backend.state.blockedFriendIds) failNotFound("Friend")
        find(friendId)
    }

    override suspend fun hideFriend(friendId: String): NetworkResult<Unit> = setHidden(friendId, hidden = true)

    override suspend fun unhideFriend(friendId: String): NetworkResult<Unit> = setHidden(friendId, hidden = false)

    override suspend fun blockFriend(friendId: String): NetworkResult<Unit> = backend.respond {
        backend.state.blockedFriendIds += find(friendId).id
    }

    override suspend fun unblockFriend(friendId: String): NetworkResult<Unit> = backend.respond {
        backend.state.blockedFriendIds -= find(friendId).id
    }

    private suspend fun setHidden(friendId: String, hidden: Boolean): NetworkResult<Unit> = backend.respond {
        backend.state.friends[friendId] = find(friendId).copy(hidden = hidden)
    }

    private fun find(friendId: String): Friend = backend.state.friends[friendId] ?: failNotFound("Friend")
}

internal class FakeNotificationsApi(private val backend: FakeBackend) : NotificationsApi {
    override suspend fun getNotifications(cursor: String?, limit: Int?): NetworkResult<CursorPage<Notification>> =
        backend.respond { backend.page(backend.state.notifications, cursor, limit) }
}
