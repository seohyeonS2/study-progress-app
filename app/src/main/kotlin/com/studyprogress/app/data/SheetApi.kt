package com.studyprogress.app.data

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class SheetApi(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build(),
) {
    suspend fun fetch(url: String): String = call(Request.Builder().url(url).build())

    /** A task deleted from the sheet counts as delivered; retrying it would never succeed. */
    suspend fun toggle(url: String, id: String, done: Boolean, checkedAt: Long) {
        val payload = buildJsonObject {
            put("action", "toggle")
            put("id", id)
            put("done", done)
            put("checked_at", checkedAt)
        }
        val request = Request.Builder().url(url)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val body = call(request)
        val reply = runCatching { Json.parseToJsonElement(body) as JsonObject }
            .getOrElse { throw IOException("시트 응답이 올바르지 않음", it) }
        val error = reply["error"]?.jsonPrimitive?.content
        if (reply["ok"]?.jsonPrimitive?.content != "true" && error != "not_found") throw IOException(error)
    }

    private suspend fun call(request: Request): String = runInterruptible(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body.string()
        }
    }
}
