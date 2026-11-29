package com.ycai.app

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AuthSession(val token: String, val email: String)

object AuthRepository {
    private const val PREFS = "ycai_session"
    private const val TOKEN = "access_token"
    private const val EMAIL = "email"

    fun loadSession(context: Context): AuthSession? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val token = prefs.getString(TOKEN, null) ?: return null
        val email = prefs.getString(EMAIL, null) ?: return null
        return AuthSession(token, email)
    }

    fun saveSession(context: Context, session: AuthSession) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(TOKEN, session.token)
            .putString(EMAIL, session.email)
            .apply()
    }

    fun clearSession(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    suspend fun authenticate(email: String, password: String, register: Boolean): AuthSession =
        withContext(Dispatchers.IO) {
            val endpoint = if (register) "v1/auth/register" else "v1/auth/login"
            val base = BuildConfig.API_BASE_URL.trimEnd('/') + "/"
            val connection = (URL(base + endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val body = JSONObject().put("email", email.trim()).put("password", password)
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = if (response.isNotBlank()) JSONObject(response) else JSONObject()
                if (code !in 200..299) {
                    val detail = json.optString("detail").ifBlank { "Не удалось выполнить запрос ($code)" }
                    throw IllegalStateException(detail)
                }
                val user = json.getJSONObject("user")
                AuthSession(json.getString("access_token"), user.getString("email"))
            } finally {
                connection.disconnect()
            }
        }
}
