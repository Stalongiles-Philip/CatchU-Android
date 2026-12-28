@file:UseSerializers(InstantSerializer::class)

package com.catchu.app.core.network.model

import java.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

@Serializable
data class User(
    val id: String,
    val displayName: String? = null,
    val phoneNumber: String? = null,
    val email: String? = null,
    val avatarUrl: String? = null,
    val city: City? = null,
    val onboardingCompleted: Boolean,
    val identities: List<IdentityProvider>
)

@Serializable
enum class IdentityProvider { PHONE, GOOGLE, FACEBOOK }

@Serializable
enum class SocialProvider { GOOGLE, FACEBOOK }

/** Null fields are not sent, which leaves them unchanged. [onboardingCompleted] can only be set to true. */
@Serializable
data class UpdateMeRequest(
    val displayName: String? = null,
    val cityId: String? = null,
    val avatarKey: String? = null,
    val onboardingCompleted: Boolean? = null
)

@Serializable
enum class AvatarContentType {
    @SerialName("image/jpeg")
    JPEG,

    @SerialName("image/png")
    PNG,

    @SerialName("image/webp")
    WEBP
}

@Serializable
data class AvatarUploadRequest(val contentType: AvatarContentType, val sizeBytes: Long)

@Serializable
data class AvatarUpload(val uploadUrl: String, val avatarKey: String, val expiresAt: Instant)

@Serializable
data class LinkIdentityRequest(val provider: SocialProvider, val token: String)

/** Where friends are found. Each source needs its own consent before it is synced. */
@Serializable
enum class SyncSource { CONTACTS, GOOGLE, FACEBOOK }

@Serializable
data class Consent(val source: SyncSource, val granted: Boolean, val updatedAt: Instant? = null)

@Serializable
data class UpdateConsentRequest(val granted: Boolean)

@Serializable
enum class DevicePlatform { ANDROID }

@Serializable
data class RegisterDeviceRequest(val pushToken: String, val platform: DevicePlatform)

@Serializable
data class Device(val id: String, val platform: DevicePlatform)

@Serializable
data class City(val id: String, val name: String, val region: String? = null, val countryCode: String)
