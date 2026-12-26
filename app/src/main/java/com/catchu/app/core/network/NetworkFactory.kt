package com.catchu.app.core.network

import java.util.concurrent.TimeUnit
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

private const val TIMEOUT_SECONDS = 15L

/** JSON settings for the API: tolerate additions by the server, and never send explicit nulls. */
@OptIn(ExperimentalSerializationApi::class)
val CatchUJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    // An enum value this app version does not know falls back to the property's default, if it has one.
    coerceInputValues = true
}

/** [logBodies] prints requests and responses, including personal data. Debug builds only. */
fun createOkHttpClient(logBodies: Boolean): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    .apply {
        if (logBodies) {
            addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                    redactHeader("Authorization")
                }
            )
        }
    }
    .build()

fun createCatchUApi(baseUrl: String, client: OkHttpClient): CatchUApi = Retrofit.Builder()
    .baseUrl(baseUrl)
    .client(client)
    .addCallAdapterFactory(NetworkResultCallAdapterFactory(CatchUJson))
    .addConverterFactory(CatchUJson.asConverterFactory("application/json".toMediaType()))
    .build()
    .create()
