package com.catchu.app.core.network.model

import java.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

// The classes in this package mirror the schemas in docs/api/openapi.yaml one to one.
// An optional field in the spec is nullable (or has a default) here.

/** A complete list, small enough not to need paging. */
@Serializable
data class ItemList<T>(val items: List<T>)

/** One page of a longer list. Pass [nextCursor] to load the next page; null means this is the last. */
@Serializable
data class CursorPage<T>(val items: List<T>, val nextCursor: String? = null)

/** RFC 7807 error body. Branch on [code]; see [ProblemCode]. */
@Serializable
data class ProblemDetail(
    val type: String = "about:blank",
    val title: String,
    val status: Int,
    val detail: String? = null,
    val instance: String? = null,
    val code: String,
    val errors: List<FieldError> = emptyList(),
    val retryAfterSeconds: Int? = null
)

@Serializable
data class FieldError(val field: String, val message: String)

/** Known values of [ProblemDetail.code]. Plain strings, because the server may add more. */
object ProblemCode {
    const val VALIDATION_FAILED = "VALIDATION_FAILED"
    const val UNAUTHORIZED = "UNAUTHORIZED"
    const val FORBIDDEN = "FORBIDDEN"
    const val NOT_FOUND = "NOT_FOUND"
    const val RATE_LIMITED = "RATE_LIMITED"
    const val OTP_INVALID = "OTP_INVALID"
    const val OTP_EXPIRED = "OTP_EXPIRED"
    const val OTP_ATTEMPTS_EXCEEDED = "OTP_ATTEMPTS_EXCEEDED"
    const val IDENTITY_IN_USE = "IDENTITY_IN_USE"
    const val CONSENT_REQUIRED = "CONSENT_REQUIRED"
    const val VERSION_CONFLICT = "VERSION_CONFLICT"
    const val INVALID_STATE = "INVALID_STATE"
}

/** Reads and writes [Instant] as ISO-8601 in UTC, for example 2026-12-14T13:30:00Z. */
object InstantSerializer : KSerializer<Instant> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("java.time.Instant", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Instant) = encoder.encodeString(value.toString())

    override fun deserialize(decoder: Decoder): Instant {
        val text = decoder.decodeString()
        return runCatching {
            Instant.parse(text)
        }.getOrElse { throw SerializationException("Bad timestamp: $text", it) }
    }
}
