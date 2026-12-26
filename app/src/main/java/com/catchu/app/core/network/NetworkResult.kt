package com.catchu.app.core.network

import com.catchu.app.core.network.model.ProblemDetail
import java.io.IOException

/**
 * Outcome of an API call. Every [CatchUApi] function returns one instead of throwing, so callers
 * handle failures with an exhaustive `when`.
 */
sealed interface NetworkResult<out T> {
    data class Success<out T>(val data: T) : NetworkResult<T>

    sealed interface Failure : NetworkResult<Nothing>

    /**
     * The server answered with a non-2xx status. [problem] is null if the body was not an RFC 7807
     * problem, for example an HTML error page from a proxy.
     */
    data class HttpError(val status: Int, val problem: ProblemDetail?) : Failure

    /** No answer: offline, timeout or connection lost. Usually worth retrying. */
    data class NetworkError(val cause: IOException) : Failure

    /** The answer could not be read, so the app and the server disagree about the contract. */
    data class UnexpectedError(val cause: Throwable) : Failure
}
