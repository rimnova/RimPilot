package com.rimnova.rimpilot.ai

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject

data class OpenRouterModel(val id: String, val name: String, val contextLength: Long?)
class OpenRouterException(message: String, val statusCode: Int? = null) : IOException(message)

/** Small OpenRouter client. The app talks to the provider directly; there is no project relay. */
class OpenRouterClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(100, TimeUnit.SECONDS)
        .build()

    suspend fun loadModels(apiKey: String): List<OpenRouterModel> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$BASE_URL/models?supported_parameters=tools")
            .header("Authorization", "Bearer $apiKey")
            .header("X-Title", "RimPilot")
            .get()
            .build()
        val root = execute(request)
        val data = root.optJSONArray("data") ?: JSONArray()
        buildList {
            for (index in 0 until data.length()) {
                val item = data.optJSONObject(index) ?: continue
                val id = item.optString("id").trim()
                if (id.isEmpty()) continue
                add(OpenRouterModel(id, item.optString("name").ifBlank { id },
                    item.optLong("context_length").takeIf { it > 0 }))
            }
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun complete(apiKey: String, model: String, messages: JSONArray, tools: JSONArray): JSONObject =
        withContext(Dispatchers.IO) {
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
            execute(request)
        }

    private fun execute(request: Request): JSONObject {
        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty().ifBlank { "OpenRouter request failed (HTTP " + response.code + ")." }
                throw OpenRouterException(message.take(500), response.code)
            }
            return runCatching { JSONObject(raw) }
                .getOrElse { throw OpenRouterException("OpenRouter returned an invalid response.") }
        }
    }

    private companion object {
        const val BASE_URL = "https://openrouter.ai/api/v1"
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
