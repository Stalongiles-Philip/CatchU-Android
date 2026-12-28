package com.catchu.app.core.network.fake

import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.Consent
import com.catchu.app.core.network.model.CursorPage
import com.catchu.app.core.network.model.Device
import com.catchu.app.core.network.model.FieldError
import com.catchu.app.core.network.model.Friend
import com.catchu.app.core.network.model.Meeting
import com.catchu.app.core.network.model.Notification
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.ProblemDetail
import com.catchu.app.core.network.model.SourceSyncStatus
import com.catchu.app.core.network.model.SyncSource
import com.catchu.app.core.network.model.SyncState
import com.catchu.app.core.network.model.User
import java.time.Clock
import java.time.Instant
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val DEFAULT_PAGE_SIZE = 20
private const val MAX_PAGE_SIZE = 100

/** Everything the fake server remembers. */
internal class FakeState(now: Instant) {
    var me: User = SeedData.me

    /** The number that signs in to [me]. Not part of [me]: like the real server, the fake does not show it. */
    var phoneNumberOfMe: String? = FakeCatchUApi.DEMO_PHONE_NUMBER
    val consents = SyncSource.entries.associateWith { Consent(it, granted = false) }.toMutableMap()
    val syncStatuses = SyncSource.entries.associateWith { neverSynced(it) }.toMutableMap()
    val devicesByToken = mutableMapOf<String, Device>()
    val friends: MutableMap<String, Friend> = SeedData.friends.associateBy { it.id }.toMutableMap()
    val blockedFriendIds = mutableSetOf<String>()
    val meetings: MutableMap<String, Meeting> = SeedData.meetings(now).associateBy { it.id }.toMutableMap()
    val notifications: List<Notification> = SeedData.notifications(now)
}

internal fun neverSynced(source: SyncSource) = SourceSyncStatus(source, SyncState.NEVER_SYNCED, matchedCount = 0)

/** State shared by the fake APIs, plus what every endpoint needs: latency, locking, errors and paging. */
internal class FakeBackend(private val clock: Clock, private val latency: Duration) {
    private val mutex = Mutex()
    private var lastId = 0

    var state = FakeState(clock.instant())
        private set

    val now: Instant get() = clock.instant()

    fun reset() {
        state = FakeState(now)
    }

    fun nextId(prefix: String): String = "$prefix-new-${++lastId}"

    /** Runs one request at a time. [block] answers by returning a value or calling [fail]. */
    suspend fun <T> respond(block: () -> T): NetworkResult<T> {
        delay(latency)
        return mutex.withLock {
            try {
                NetworkResult.Success(block())
            } catch (e: FakeProblemException) {
                NetworkResult.HttpError(e.problem.status, e.problem)
            }
        }
    }

    fun <T> page(items: List<T>, cursor: String?, limit: Int?): CursorPage<T> {
        val size = limit ?: DEFAULT_PAGE_SIZE
        if (size !in 1..MAX_PAGE_SIZE) failValidation("limit", "must be between 1 and $MAX_PAGE_SIZE")
        val start = if (cursor == null) 0 else cursor.toIntOrNull()
        if (start == null || start !in 0..items.size) failValidation("cursor", "is not valid")
        val end = minOf(start + size, items.size)
        return CursorPage(items.subList(start, end).toList(), nextCursor = end.takeIf { it < items.size }?.toString())
    }
}

/** Carries an error response out of [FakeBackend.respond]. Never reaches the app. */
internal class FakeProblemException(val problem: ProblemDetail) : Exception(problem.code)

internal fun fail(status: Int, code: String, title: String, retryAfterSeconds: Int? = null): Nothing =
    throw FakeProblemException(
        ProblemDetail(title = title, status = status, code = code, retryAfterSeconds = retryAfterSeconds)
    )

internal fun failValidation(field: String, message: String): Nothing = throw FakeProblemException(
    ProblemDetail(
        title = "Invalid request",
        status = HttpStatus.BAD_REQUEST,
        code = ProblemCode.VALIDATION_FAILED,
        errors = listOf(FieldError(field, message))
    )
)

internal fun failNotFound(what: String): Nothing = fail(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND, "$what not found")

internal object HttpStatus {
    const val BAD_REQUEST = 400
    const val UNAUTHORIZED = 401
    const val FORBIDDEN = 403
    const val NOT_FOUND = 404
    const val CONFLICT = 409
    const val TOO_MANY_REQUESTS = 429
}
