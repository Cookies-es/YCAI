package com.ycai.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object YcaiApi {
    suspend fun generate(baseUrl: String, apiKey: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            val normalized = baseUrl.trim().trimEnd('/')
            require(normalized.startsWith("https://") || normalized.startsWith("http://10.0.2.2") ||
                normalized.startsWith("http://127.0.0.1") || normalized.startsWith("http://localhost")) {
                "Для удалённого сервера нужен HTTPS."
            }
            require(apiKey.isNotBlank()) { "Укажи API-ключ своего сервера." }
            val connection = (URL("$normalized/v1/generate").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 90_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            try {
                val body = JSONObject().put("prompt", prompt).put("max_new_tokens", 160).toString()
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val payload = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val json = runCatching { JSONObject(payload) }.getOrNull()
                if (code !in 200..299) {
                    val detail = json?.optString("detail")?.takeIf { it.isNotBlank() }
                    throw IllegalStateException(detail ?: "Сервер ответил HTTP $code")
                }
                json?.optString("text")?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Сервер вернул пустой ответ.")
            } finally {
                connection.disconnect()
            }
        }
}
