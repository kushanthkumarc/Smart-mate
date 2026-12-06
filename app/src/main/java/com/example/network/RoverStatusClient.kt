package com.example.network

import com.squareup.moshi.JsonReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class RoverDestination(
    val n: String = "",
    val r: String = "",
)

data class RoverDelivery(
    val id: String = "",
    val otp: String = "",
    val token: String = "",
    val left: Int = -1,
    val verified: Boolean = false,
    val active: Boolean = false,
    val tries: Int = 0,
    val max: Int = 0,
)

data class RoverStatusPayload(
    val raw: String = "",
    val dest: Int = 0,
    val dests: List<RoverDestination> = emptyList(),
    val d: RoverDelivery = RoverDelivery(),
)

sealed interface RoverFetchResult {
    data class Success(val payload: RoverStatusPayload) : RoverFetchResult
    data object Unauthorized : RoverFetchResult
    data class Failure(val reason: String) : RoverFetchResult
}

interface RoverStatusDataSource {
    suspend fun fetchStatus(): RoverFetchResult
}

class OkHttpRoverStatusDataSource(
    private val statusUrl: String = DEFAULT_STATUS_URL,
    private val client: OkHttpClient = defaultClient(),
) : RoverStatusDataSource {

    override suspend fun fetchStatus(): RoverFetchResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(statusUrl)
            .get()
            .header("Cache-Control", "no-store")
            .build()

        val call = client.newCall(request)
        suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) {
                        continuation.resume(RoverFetchResult.Failure(e.message ?: "Network error"))
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        if (!continuation.isActive) return
                        when {
                            res.code == 401 -> continuation.resume(RoverFetchResult.Unauthorized)
                            !res.isSuccessful -> continuation.resume(
                                RoverFetchResult.Failure("HTTP ${res.code}"),
                            )
                            else -> {
                                val bodyText = try {
                                    res.body?.string().orEmpty()
                                } catch (e: IOException) {
                                    continuation.resume(
                                        RoverFetchResult.Failure(e.message ?: "Read error"),
                                    )
                                    return
                                }
                                val parsed = parseStatusJson(bodyText)
                                if (parsed != null) {
                                    continuation.resume(RoverFetchResult.Success(parsed))
                                } else {
                                    continuation.resume(RoverFetchResult.Failure("Invalid JSON"))
                                }
                            }
                        }
                    }
                }
            })
        }
    }

    companion object {
        const val DEFAULT_STATUS_URL = "http://192.168.4.1/api/status"
        const val TIMEOUT_MS = 1_500L

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .writeTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .callTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .cache(null)
            .build()

        fun parseStatusJson(json: String): RoverStatusPayload? {
            if (json.isBlank()) return null
            return try {
                val buffer = Buffer().writeUtf8(json)
                val reader = JsonReader.of(buffer)
                reader.isLenient = true
                if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return null

                var raw = ""
                var dest = 0
                var dests = emptyList<RoverDestination>()
                var delivery = RoverDelivery()

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        // Use raw, never state
                        "raw" -> raw = reader.readFlexString()
                        "dest" -> dest = reader.readFlexInt(0)
                        "dests" -> dests = reader.readDestinations()
                        "d" -> delivery = reader.readDelivery()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                RoverStatusPayload(
                    raw = raw,
                    dest = dest,
                    dests = dests,
                    d = delivery,
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun JsonReader.readDestinations(): List<RoverDestination> {
            if (peek() == JsonReader.Token.NULL) {
                nextNull<Unit>()
                return emptyList()
            }
            if (peek() != JsonReader.Token.BEGIN_ARRAY) {
                skipValue()
                return emptyList()
            }
            val list = mutableListOf<RoverDestination>()
            beginArray()
            while (hasNext()) {
                if (peek() == JsonReader.Token.BEGIN_OBJECT) {
                    var n = ""
                    var r = ""
                    beginObject()
                    while (hasNext()) {
                        when (nextName()) {
                            "n" -> n = readFlexString()
                            "r" -> r = readFlexString()
                            else -> skipValue()
                        }
                    }
                    endObject()
                    list.add(RoverDestination(n = n, r = r))
                } else {
                    skipValue()
                }
            }
            endArray()
            return list
        }

        private fun JsonReader.readDelivery(): RoverDelivery {
            if (peek() == JsonReader.Token.NULL) {
                nextNull<Unit>()
                return RoverDelivery()
            }
            if (peek() != JsonReader.Token.BEGIN_OBJECT) {
                skipValue()
                return RoverDelivery()
            }
            var id = ""
            var otp = ""
            var token = ""
            var left = -1
            var verified = false
            var active = false
            var tries = 0
            var max = 0

            beginObject()
            while (hasNext()) {
                when (nextName()) {
                    "id" -> id = readFlexString()
                    "otp" -> otp = readFlexString()
                    "token" -> token = readFlexString()
                    "left" -> left = readFlexInt(-1)
                    "verified" -> verified = readFlexBoolean(false)
                    "active" -> active = readFlexBoolean(false)
                    "tries" -> tries = readFlexInt(0)
                    "max" -> max = readFlexInt(0)
                    else -> skipValue()
                }
            }
            endObject()

            return RoverDelivery(
                id = id,
                otp = otp,
                token = token,
                left = left,
                verified = verified,
                active = active,
                tries = tries,
                max = max,
            )
        }

        private fun JsonReader.readFlexString(): String = when (peek()) {
            JsonReader.Token.STRING, JsonReader.Token.NUMBER -> nextString()
            JsonReader.Token.NULL -> {
                nextNull<Unit>()
                ""
            }
            else -> {
                skipValue()
                ""
            }
        }

        private fun JsonReader.readFlexInt(default: Int): Int = when (peek()) {
            JsonReader.Token.NUMBER -> nextInt()
            JsonReader.Token.STRING -> nextString().toIntOrNull() ?: default
            JsonReader.Token.NULL -> {
                nextNull<Unit>()
                default
            }
            else -> {
                skipValue()
                default
            }
        }

        private fun JsonReader.readFlexBoolean(default: Boolean): Boolean = when (peek()) {
            JsonReader.Token.BOOLEAN -> nextBoolean()
            JsonReader.Token.STRING -> nextString().toBooleanStrictOrNull() ?: default
            JsonReader.Token.NUMBER -> nextInt() != 0
            JsonReader.Token.NULL -> {
                nextNull<Unit>()
                default
            }
            else -> {
                skipValue()
                default
            }
        }
    }
}
