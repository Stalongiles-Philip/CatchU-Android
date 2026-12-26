package com.catchu.app.core.network

import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.AvatarUpload
import com.catchu.app.core.network.model.AvatarUploadRequest
import com.catchu.app.core.network.model.City
import com.catchu.app.core.network.model.Consent
import com.catchu.app.core.network.model.CreateMeetingRequest
import com.catchu.app.core.network.model.CursorPage
import com.catchu.app.core.network.model.Device
import com.catchu.app.core.network.model.FacebookFriendsSyncRequest
import com.catchu.app.core.network.model.FacebookSignInRequest
import com.catchu.app.core.network.model.Friend
import com.catchu.app.core.network.model.FriendScope
import com.catchu.app.core.network.model.GoogleContactsSyncRequest
import com.catchu.app.core.network.model.GoogleSignInRequest
import com.catchu.app.core.network.model.ItemList
import com.catchu.app.core.network.model.LinkIdentityRequest
import com.catchu.app.core.network.model.Meeting
import com.catchu.app.core.network.model.MeetingPeriod
import com.catchu.app.core.network.model.Notification
import com.catchu.app.core.network.model.OtpChallenge
import com.catchu.app.core.network.model.OtpRequest
import com.catchu.app.core.network.model.PhoneContactsSyncRequest
import com.catchu.app.core.network.model.PhoneContactsSyncResult
import com.catchu.app.core.network.model.ProposeTimeRequest
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.network.model.RegisterDeviceRequest
import com.catchu.app.core.network.model.SourceSyncStatus
import com.catchu.app.core.network.model.SyncSource
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.UpdateConsentRequest
import com.catchu.app.core.network.model.UpdateMeRequest
import com.catchu.app.core.network.model.UpdateMeetingRequest
import com.catchu.app.core.network.model.UpdateRsvpRequest
import com.catchu.app.core.network.model.User
import com.catchu.app.core.network.model.VerifyOtpRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The CatchU backend, as specified in docs/api/openapi.yaml. Function names match the spec's
 * operation ids, and OpenApiContractTest fails if the two drift apart.
 *
 * The `prod` flavor binds the Retrofit implementation and the `mock` flavor binds FakeCatchUApi.
 *
 * Calls carry the session's access token unless they are marked [Unauthenticated].
 */
interface CatchUApi :
    AuthApi,
    MeApi,
    CitiesApi,
    ContactsApi,
    FriendsApi,
    MeetingsApi,
    NotificationsApi

interface AuthApi {
    @Unauthenticated
    @POST("v1/auth/otp/request")
    suspend fun requestOtp(@Body request: OtpRequest): NetworkResult<OtpChallenge>

    @Unauthenticated
    @POST("v1/auth/otp/verify")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): NetworkResult<AuthSession>

    @Unauthenticated
    @POST("v1/auth/google")
    suspend fun signInWithGoogle(@Body request: GoogleSignInRequest): NetworkResult<AuthSession>

    @Unauthenticated
    @POST("v1/auth/facebook")
    suspend fun signInWithFacebook(@Body request: FacebookSignInRequest): NetworkResult<AuthSession>

    @Unauthenticated
    @POST("v1/auth/refresh")
    suspend fun refreshTokens(@Body request: RefreshTokenRequest): NetworkResult<TokenPair>

    @POST("v1/auth/logout")
    suspend fun logout(@Body request: RefreshTokenRequest): NetworkResult<Unit>

    @POST("v1/auth/logout-all")
    suspend fun logoutAll(): NetworkResult<Unit>
}

interface MeApi {
    @GET("v1/me")
    suspend fun getMe(): NetworkResult<User>

    @PATCH("v1/me")
    suspend fun updateMe(@Body request: UpdateMeRequest): NetworkResult<User>

    @DELETE("v1/me")
    suspend fun deleteMe(): NetworkResult<Unit>

    @POST("v1/me/avatar")
    suspend fun createAvatarUpload(@Body request: AvatarUploadRequest): NetworkResult<AvatarUpload>

    @POST("v1/me/identities")
    suspend fun linkIdentity(@Body request: LinkIdentityRequest): NetworkResult<User>

    @GET("v1/me/consents")
    suspend fun getConsents(): NetworkResult<ItemList<Consent>>

    @PUT("v1/me/consents/{source}")
    suspend fun updateConsent(
        @Path("source") source: SyncSource,
        @Body request: UpdateConsentRequest
    ): NetworkResult<Consent>

    @POST("v1/me/devices")
    suspend fun registerDevice(@Body request: RegisterDeviceRequest): NetworkResult<Device>

    @DELETE("v1/me/devices/{deviceId}")
    suspend fun deleteDevice(@Path("deviceId") deviceId: String): NetworkResult<Unit>
}

interface CitiesApi {
    @GET("v1/cities")
    suspend fun searchCities(@Query("query") query: String): NetworkResult<ItemList<City>>
}

interface ContactsApi {
    @POST("v1/contacts/sync")
    suspend fun syncPhoneContacts(@Body request: PhoneContactsSyncRequest): NetworkResult<PhoneContactsSyncResult>

    @POST("v1/contacts/sync/google")
    suspend fun syncGoogleContacts(@Body request: GoogleContactsSyncRequest): NetworkResult<SourceSyncStatus>

    @POST("v1/contacts/sync/facebook")
    suspend fun syncFacebookFriends(@Body request: FacebookFriendsSyncRequest): NetworkResult<SourceSyncStatus>

    @GET("v1/contacts/sync/status")
    suspend fun getSyncStatus(): NetworkResult<ItemList<SourceSyncStatus>>
}

interface FriendsApi {
    @GET("v1/friends")
    suspend fun getFriends(
        @Query("scope") scope: FriendScope,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null
    ): NetworkResult<CursorPage<Friend>>

    @GET("v1/friends/{friendId}")
    suspend fun getFriend(@Path("friendId") friendId: String): NetworkResult<Friend>

    @PUT("v1/friends/{friendId}/hide")
    suspend fun hideFriend(@Path("friendId") friendId: String): NetworkResult<Unit>

    @DELETE("v1/friends/{friendId}/hide")
    suspend fun unhideFriend(@Path("friendId") friendId: String): NetworkResult<Unit>

    @PUT("v1/friends/{friendId}/block")
    suspend fun blockFriend(@Path("friendId") friendId: String): NetworkResult<Unit>

    @DELETE("v1/friends/{friendId}/block")
    suspend fun unblockFriend(@Path("friendId") friendId: String): NetworkResult<Unit>
}

interface MeetingsApi {
    @GET("v1/meetings")
    suspend fun getMeetings(
        @Query("period") period: MeetingPeriod,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null
    ): NetworkResult<CursorPage<Meeting>>

    @POST("v1/meetings")
    suspend fun createMeeting(@Body request: CreateMeetingRequest): NetworkResult<Meeting>

    @GET("v1/meetings/{meetingId}")
    suspend fun getMeeting(@Path("meetingId") meetingId: String): NetworkResult<Meeting>

    @PATCH("v1/meetings/{meetingId}")
    suspend fun updateMeeting(
        @Path("meetingId") meetingId: String,
        @Body request: UpdateMeetingRequest
    ): NetworkResult<Meeting>

    @POST("v1/meetings/{meetingId}/cancel")
    suspend fun cancelMeeting(@Path("meetingId") meetingId: String): NetworkResult<Meeting>

    @PUT("v1/meetings/{meetingId}/rsvp")
    suspend fun updateRsvp(
        @Path("meetingId") meetingId: String,
        @Body request: UpdateRsvpRequest
    ): NetworkResult<Meeting>

    @POST("v1/meetings/{meetingId}/proposals")
    suspend fun proposeTime(
        @Path("meetingId") meetingId: String,
        @Body request: ProposeTimeRequest
    ): NetworkResult<Meeting>

    @POST("v1/meetings/{meetingId}/proposals/{proposalId}/accept")
    suspend fun acceptProposal(
        @Path("meetingId") meetingId: String,
        @Path("proposalId") proposalId: String
    ): NetworkResult<Meeting>

    @POST("v1/meetings/{meetingId}/proposals/{proposalId}/reject")
    suspend fun rejectProposal(
        @Path("meetingId") meetingId: String,
        @Path("proposalId") proposalId: String
    ): NetworkResult<Meeting>
}

interface NotificationsApi {
    @GET("v1/notifications")
    suspend fun getNotifications(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null
    ): NetworkResult<CursorPage<Notification>>
}
