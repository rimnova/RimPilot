package com.rimnova.rimpilot.ai

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject

data class OpenRouterModel(val id: String, val name: String, val contextLength: Long?)
class OpenRouterException(message: String, val statusCode: Int? = null) : IOException(message)

/** Small OpenRouter client. Requests are cancellable so Stop can cancel an in-flight HTTP call. */
class OpenRouterClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(100, TimeUnit.SECONDS)
        .build()

    suspend fun loadModels(apiKey: String): List<OpenRouterModel> {
        val request = Request.Builder()
            .url("$BASE_URL/models?supported_parameters=tools")
            .header("Authorization", "Bearer $apiKey")
            .header("X-Title", "RimPilot")
            .get()
            .build()
        val root = execute(request)
        val data = root.optJSONArray("data") ?: JSONArray()
        return buildList {
            for (index in 0 until data.length()) {
                val item = data.optJSONObject(index) ?: continue
                val id = item.optString("id").trim()
                if (id.isEmpty()) continue
                add(OpenRouterModel(
                    id = id,
                    name = item.optString("name").ifBlank { id },
                    contextLength = item.optLong("context_length").takeIf { it > 0 }
                ))
            }
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun complete(
        apiKey: String,
        model: String,
        messages: JSONArray,
        tools: JSONArray
    ): JSONObject {
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("tools", tools)
            .put("tool_choice", "auto")
            .put("temperature", 0.2)
            .toString()
            .toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url("$BASE_URL/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("X-Title", "RimPilot")
            .header("Content-Type", "application/json")
            .post(body)
            .build()
        return execute(request)
    }

    private suspend fun execute(request: Request): JSONObject =
        suspendCancellableCoroutine { continuation ->
            val call = http.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, error: IOException) {
                    if (continuation.isActive) continuation.resumeWithException(error)
                }

                override fun onResponse(call: Call, response: Response) {
                    val parsed = try {
                        response.use {
                            val raw = it.body?.string().orEmpty()
                            if (!it.isSuccessful) {
                                val message = runCatching {
                                    JSONObject(raw).optJSONObject("error")?.optString("message")
                                }.getOrNull().orEmpty()
                                    .ifBlank { "OpenRouter request failed (HTTP " + it.code + ")." }
                                throw OpenRouterException(message.take(500), it.code)
                            }
                            runCatching { JSONObject(raw) }
                                .getOrElse { throw OpenRouterException("OpenRouter returned an invalid response.") }
                        }
                    } catch (error: Exception) {
                        if (continuation.isActive) continuation.resumeWithException(error)
                        return
                    }
                    if (continuation.isActive) continuation.resume(parsed)
                }
            })
        }

    private companion object {
        const val BASE_URL = "https://openrouter.ai/api/v1"
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
