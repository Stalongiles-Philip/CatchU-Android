package com.catchu.app.core.network

import com.catchu.app.core.network.model.ProblemDetail
import java.io.IOException
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Request
import okio.Timeout
import retrofit2.Call
import retrofit2.CallAdapter
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit

/** Lets Retrofit functions return [NetworkResult]; maps every HTTP and I/O failure to a value. */
class NetworkResultCallAdapterFactory(private val json: Json) : CallAdapter.Factory() {
    // Retrofit presents `suspend fun f(): NetworkResult<T>` to adapters as `Call<NetworkResult<T>>`.
    override fun get(returnType: Type, annotations: Array<out Annotation>, retrofit: Retrofit): CallAdapter<*, *>? {
        val resultType = (returnType as? ParameterizedType)
            ?.takeIf { getRawType(it) == Call::class.java }
            ?.let { getParameterUpperBound(0, it) as? ParameterizedType }
            ?.takeIf { getRawType(it) == NetworkResult::class.java }
        return resultType?.let { NetworkResultCallAdapter(getParameterUpperBound(0, it), json) }
    }
}

private class NetworkResultCallAdapter(private val bodyType: Type, private val json: Json) :
    CallAdapter<Any, Call<NetworkResult<Any>>> {
    override fun responseType(): Type = bodyType

    override fun adapt(call: Call<Any>): Call<NetworkResult<Any>> = NetworkResultCall(call, bodyType, json)
}

private class NetworkResultCall(private val delegate: Call<Any>, private val bodyType: Type, private val json: Json) :
    Call<NetworkResult<Any>> {
    override fun enqueue(callback: Callback<NetworkResult<Any>>) = delegate.enqueue(
        object : Callback<Any> {
            override fun onResponse(call: Call<Any>, response: Response<Any>) = deliver(response.toNetworkResult())

            override fun onFailure(call: Call<Any>, t: Throwable) = deliver(
                if (t is IOException) NetworkResult.NetworkError(t) else NetworkResult.UnexpectedError(t)
            )

            private fun deliver(result: NetworkResult<Any>) =
                callback.onResponse(this@NetworkResultCall, Response.success(result))
        }
    )

    private fun Response<Any>.toNetworkResult(): NetworkResult<Any> {
        val body = body()
        return when {
            !isSuccessful -> NetworkResult.HttpError(code(), json.decodeProblemOrNull(errorBody()?.string()))
            body != null -> NetworkResult.Success(body)
            // 204 No Content has no body.
            bodyType == Unit::class.java -> NetworkResult.Success(Unit)
            else -> NetworkResult.UnexpectedError(SerializationException("Empty body for HTTP ${code()}"))
        }
    }

    override fun clone(): Call<NetworkResult<Any>> = NetworkResultCall(delegate.clone(), bodyType, json)

    override fun execute(): Response<NetworkResult<Any>> =
        throw UnsupportedOperationException("NetworkResult is only supported in suspend functions")

    override fun isExecuted(): Boolean = delegate.isExecuted

    override fun cancel() = delegate.cancel()

    override fun isCanceled(): Boolean = delegate.isCanceled

    override fun request(): Request = delegate.request()

    override fun timeout(): Timeout = delegate.timeout()
}

/** Null when [body] is missing or is not a problem document. */
internal fun Json.decodeProblemOrNull(body: String?): ProblemDetail? = body?.let {
    runCatching { decodeFromString<ProblemDetail>(it) }.getOrNull()
}
