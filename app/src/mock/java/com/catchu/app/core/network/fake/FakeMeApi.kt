package com.catchu.app.core.network.fake

import com.catchu.app.core.network.CitiesApi
import com.catchu.app.core.network.MeApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AvatarUpload
import com.catchu.app.core.network.model.AvatarUploadRequest
import com.catchu.app.core.network.model.City
import com.catchu.app.core.network.model.Consent
import com.catchu.app.core.network.model.Device
import com.catchu.app.core.network.model.IdentityProvider
import com.catchu.app.core.network.model.ItemList
import com.catchu.app.core.network.model.LinkIdentityRequest
import com.catchu.app.core.network.model.RegisterDeviceRequest
import com.catchu.app.core.network.model.SocialProvider
import com.catchu.app.core.network.model.SyncSource
import com.catchu.app.core.network.model.UpdateConsentRequest
import com.catchu.app.core.network.model.UpdateMeRequest
import com.catchu.app.core.network.model.User
import java.time.Duration

private const val MAX_NAME_LENGTH = 50
private const val MAX_AVATAR_BYTES = 5L * 1024 * 1024
private const val MIN_CITY_QUERY_LENGTH = 2
private const val MAX_CITY_RESULTS = 20
private const val STORAGE_URL = "https://storage.catchu.invalid"
private val UPLOAD_URL_LIFETIME = Duration.ofMinutes(10)

internal class FakeMeApi(private val backend: FakeBackend) : MeApi {
    override suspend fun getMe(): NetworkResult<User> = backend.respond { backend.state.me }

    override suspend fun updateMe(request: UpdateMeRequest): NetworkResult<User> = backend.respond {
        val name = request.displayName?.trim()
        if (name != null && name.length !in 1..MAX_NAME_LENGTH) {
            failValidation("displayName", "must be 1 to $MAX_NAME_LENGTH characters")
        }
        val city = request.cityId?.let { id ->
            SeedData.cities.find { it.id == id } ?: failValidation("cityId", "is not a known city")
        }
        val me = backend.state.me
        val updated = me.copy(
            displayName = name ?: me.displayName,
            city = city ?: me.city,
            avatarUrl = request.avatarKey?.let { "$STORAGE_URL/$it" } ?: me.avatarUrl
        )
        updated.copy(onboardingCompleted = updated.displayName != null && updated.city != null)
            .also { backend.state.me = it }
    }

    override suspend fun deleteMe(): NetworkResult<Unit> = backend.respond { backend.reset() }

    override suspend fun createAvatarUpload(request: AvatarUploadRequest): NetworkResult<AvatarUpload> =
        backend.respond {
            if (request.sizeBytes !in 1..MAX_AVATAR_BYTES) failValidation("sizeBytes", "must be at most 5 MB")
            val key = "avatars/${backend.nextId("avatar")}"
            AvatarUpload("$STORAGE_URL/$key", key, expiresAt = backend.now.plus(UPLOAD_URL_LIFETIME))
        }

    override suspend fun linkIdentity(request: LinkIdentityRequest): NetworkResult<User> = backend.respond {
        if (request.token.isBlank()) failValidation("token", "must not be blank")
        val provider = when (request.provider) {
            SocialProvider.GOOGLE -> IdentityProvider.GOOGLE
            SocialProvider.FACEBOOK -> IdentityProvider.FACEBOOK
        }
        val me = backend.state.me
        me.copy(identities = (me.identities + provider).distinct()).also { backend.state.me = it }
    }

    override suspend fun getConsents(): NetworkResult<ItemList<Consent>> =
        backend.respond { ItemList(backend.state.consents.values.toList()) }

    override suspend fun updateConsent(source: SyncSource, request: UpdateConsentRequest): NetworkResult<Consent> =
        backend.respond {
            if (!request.granted) backend.state.syncStatuses[source] = neverSynced(source)
            Consent(source, request.granted, updatedAt = backend.now).also { backend.state.consents[source] = it }
        }

    override suspend fun registerDevice(request: RegisterDeviceRequest): NetworkResult<Device> = backend.respond {
        if (request.pushToken.isBlank()) failValidation("pushToken", "must not be blank")
        backend.state.devicesByToken.getOrPut(request.pushToken) { Device(backend.nextId("device"), request.platform) }
    }

    override suspend fun deleteDevice(deviceId: String): NetworkResult<Unit> = backend.respond {
        val removed = backend.state.devicesByToken.values.removeAll { it.id == deviceId }
        if (!removed) failNotFound("Device")
    }
}

internal class FakeCitiesApi(private val backend: FakeBackend) : CitiesApi {
    override suspend fun searchCities(query: String): NetworkResult<ItemList<City>> = backend.respond {
        val prefix = query.trim()
        if (prefix.length < MIN_CITY_QUERY_LENGTH) {
            failValidation("query", "must be at least $MIN_CITY_QUERY_LENGTH characters")
        }
        ItemList(SeedData.cities.filter { it.name.startsWith(prefix, ignoreCase = true) }.take(MAX_CITY_RESULTS))
    }
}
